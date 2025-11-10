package com.greenhouse.controller;

import com.greenhouse.model.Device;
import com.greenhouse.model.Zone;
import com.greenhouse.model.Sensor;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.repository.ZoneRepository;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.repository.AlertRepository;
import com.greenhouse.repository.SpeciesRepository;
import com.greenhouse.service.MetricsService;
import com.greenhouse.repository.SensorReadingRepository;
import com.greenhouse.dto.LatestMetricDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.transaction.Transactional;

import java.util.Map;

@RestController
@RequestMapping("/")
public class DeviceController {
    private final DeviceRepository deviceRepository;
    private final ZoneRepository zoneRepository;
    private final SensorRepository sensorRepository;
    private final AlertRepository alertRepository;
    private final SpeciesRepository speciesRepository;
    private final MetricsService metricsService;
    private final SensorReadingRepository sensorReadingRepository;

    public DeviceController(DeviceRepository deviceRepository, ZoneRepository zoneRepository, SensorRepository sensorRepository, AlertRepository alertRepository, SpeciesRepository speciesRepository, MetricsService metricsService, SensorReadingRepository sensorReadingRepository) {
        this.deviceRepository = deviceRepository;
        this.zoneRepository = zoneRepository;
        this.sensorRepository = sensorRepository;
        this.alertRepository = alertRepository;
        this.speciesRepository = speciesRepository;
        this.metricsService = metricsService;
        this.sensorReadingRepository = sensorReadingRepository;
    }

    @PostMapping("/zones/{zoneId}/devices")
    @Transactional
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
            temp.setCalibrationOffset(0d);
            temp.setIsActive(Boolean.TRUE);
            sensorRepository.save(temp);

            Sensor humidity = new Sensor();
            humidity.setDevice(d);
            humidity.setMetric("humidity");
            humidity.setUnit("%");
            humidity.setCalibrationOffset(0d);
            humidity.setIsActive(Boolean.TRUE);
            sensorRepository.save(humidity);

            Sensor soil = new Sensor();
            soil.setDevice(d);
            soil.setMetric("soil_moisture");
            soil.setUnit("%");
            soil.setCalibrationOffset(0d);
            soil.setIsActive(Boolean.TRUE);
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
    @Transactional
    public ResponseEntity<?> deleteDevice(@PathVariable Long deviceId) {
        if (!deviceRepository.existsById(deviceId)) return ResponseEntity.notFound().build();
        try {
            // Cleanup dependent data under this device to keep DB consistent
            java.util.List<Sensor> sensors = sensorRepository.findByDevice_Id(deviceId);
            for (Sensor s : sensors) {
                sensorReadingRepository.deleteBySensor_Id(s.getId());
                alertRepository.deleteBySensor_Id(s.getId());
            }
            // delete sensors under device
            sensorRepository.deleteByDevice_Id(deviceId);
            // delete species linked to the device
            speciesRepository.deleteByDevice_Id(deviceId);
            // finally delete device
            deviceRepository.deleteById(deviceId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // Return a clearer message to help troubleshooting constraints
            return ResponseEntity.status(500).body(java.util.Map.of(
                    "error", "delete_failed",
                    "message", e.getMessage()
            ));
        }
    }
}