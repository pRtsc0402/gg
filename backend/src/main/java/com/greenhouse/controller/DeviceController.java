package com.greenhouse.controller;

import com.greenhouse.model.Device;
import com.greenhouse.model.Zone;
import com.greenhouse.model.Sensor;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.repository.ZoneRepository;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.service.MetricsService;
import com.greenhouse.dto.LatestMetricDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/")
public class DeviceController {
    private final DeviceRepository deviceRepository;
    private final ZoneRepository zoneRepository;
    private final SensorRepository sensorRepository;
    private final MetricsService metricsService;

    public DeviceController(DeviceRepository deviceRepository, ZoneRepository zoneRepository, SensorRepository sensorRepository, MetricsService metricsService) {
        this.deviceRepository = deviceRepository;
        this.zoneRepository = zoneRepository;
        this.sensorRepository = sensorRepository;
        this.metricsService = metricsService;
    }

    @PostMapping("/zones/{zoneId}/devices")
    public ResponseEntity<?> createDevice(@PathVariable Long zoneId, @RequestBody Map<String, Object> payload) {
        Zone zone = zoneRepository.findById(zoneId).orElse(null);
        if (zone == null) return ResponseEntity.notFound().build();
        Device d = new Device();
        d.setZone(zone);
        d.setName((String) payload.getOrDefault("name", "Unnamed"));
        d.setModel((String) payload.get("model"));
        d.setSerialNo((String) payload.get("serialNo"));
        Object isActive = payload.get("isActive");
        if (isActive instanceof Boolean) d.setIsActive((Boolean) isActive);
        deviceRepository.save(d);
        // Auto-create sensors for this device only if none exist
        java.util.List<Sensor> existing = sensorRepository.findByDevice_Id(d.getId());
        if (existing == null || existing.isEmpty()) {
            Sensor temp = new Sensor();
            temp.setDevice(d);
            temp.setMetric("temperature");
            temp.setUnit("degC");
            sensorRepository.save(temp);

            Sensor humidity = new Sensor();
            humidity.setDevice(d);
            humidity.setMetric("humidity");
            humidity.setUnit("%");
            sensorRepository.save(humidity);

            Sensor soil = new Sensor();
            soil.setDevice(d);
            soil.setMetric("soil_moisture");
            soil.setUnit("%");
            sensorRepository.save(soil);
        }
        return ResponseEntity.ok(d);
    }

    @GetMapping("/devices/{deviceId}/metrics/latest")
    public ResponseEntity<java.util.List<LatestMetricDto>> getLatestMetricsByDevice(@PathVariable Long deviceId) {
        return ResponseEntity.ok(metricsService.getLatestMetricsByDevice(deviceId));
    }

    @GetMapping("/devices/{deviceId}/sensors")
    public ResponseEntity<java.util.List<Map<String, Object>>> getDeviceSensors(@PathVariable Long deviceId, @RequestParam(required = false) String metric) {
        java.util.List<Sensor> sensors = sensorRepository.findByDevice_Id(deviceId);
        java.util.List<Map<String, Object>> dto = new java.util.ArrayList<>();
        for (Sensor s : sensors) {
            if (metric != null && !metric.isBlank() && !metric.equalsIgnoreCase(s.getMetric())) continue;
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", s.getId());
            m.put("metric", s.getMetric());
            m.put("unit", s.getUnit());
            dto.add(m);
        }
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/devices/{deviceId}")
    public ResponseEntity<?> updateDevice(@PathVariable Long deviceId, @RequestBody Map<String, Object> payload) {
        Device d = deviceRepository.findById(deviceId).orElse(null);
        if (d == null) return ResponseEntity.notFound().build();
        if (payload.containsKey("name")) d.setName((String) payload.get("name"));
        if (payload.containsKey("model")) d.setModel((String) payload.get("model"));
        if (payload.containsKey("serialNo")) d.setSerialNo((String) payload.get("serialNo"));
        if (payload.containsKey("isActive")) {
            Object isActive = payload.get("isActive");
            if (isActive instanceof Boolean) d.setIsActive((Boolean) isActive);
        }
        deviceRepository.save(d);
        return ResponseEntity.ok(d);
    }

    @DeleteMapping("/devices/{deviceId}")
    public ResponseEntity<?> deleteDevice(@PathVariable Long deviceId) {
        if (!deviceRepository.existsById(deviceId)) return ResponseEntity.notFound().build();
        deviceRepository.deleteById(deviceId);
        return ResponseEntity.ok().build();
    }
}