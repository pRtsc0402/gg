package com.greenhouse.controller;

import com.greenhouse.model.Sensor;
import com.greenhouse.model.Device;
import com.greenhouse.repository.SensorReadingRepository;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.service.MetricsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;
import com.greenhouse.dto.DeviceSummary;
import com.greenhouse.dto.SensorSummary;
import com.greenhouse.dto.ZoneSummary;
import com.greenhouse.repository.ZoneRepository;

@RestController
@RequestMapping("/zones")
@CrossOrigin(origins = "http://localhost:5173")
public class ZoneController {
    private final MetricsService metricsService;
    private final SensorRepository sensorRepository;
    private final DeviceRepository deviceRepository;
    private final ZoneRepository zoneRepository;

    public ZoneController(MetricsService metricsService, SensorRepository sensorRepository, DeviceRepository deviceRepository, ZoneRepository zoneRepository) {
        this.metricsService = metricsService;
        this.sensorRepository = sensorRepository;
        this.deviceRepository = deviceRepository;
        this.zoneRepository = zoneRepository;
    }

    @GetMapping("/{zoneId}/metrics/latest")
    public java.util.List<com.greenhouse.dto.LatestMetricDto> getLatestMetrics(@PathVariable Long zoneId) {
        return metricsService.getLatestMetricsByZone(zoneId);
    }

    @GetMapping("/{zoneId}/sensors")
    public List<SensorSummary> getSensors(@PathVariable Long zoneId,
                                          @RequestParam(required = false) String metric) {
        List<Sensor> sensors = (metric == null || metric.isBlank())
                ? sensorRepository.findByDevice_Zone_Id(zoneId)
                : sensorRepository.findByDevice_Zone_IdAndMetric(zoneId, metric);
        return sensors.stream().map(s -> new SensorSummary(s.getId(), s.getMetric(), s.getUnit()))
                .collect(Collectors.toList());
    }

    @GetMapping("/{zoneId}/devices")
    public List<DeviceSummary> getDevices(@PathVariable Long zoneId) {
        List<Device> devices = deviceRepository.findByZone_Id(zoneId);
        // status by last reading within 1 hour
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        return devices.stream().map(d -> {
            List<Sensor> sensors = sensorRepository.findByDevice_Zone_IdAndMetric(zoneId, "temperature");
            // try any sensor under this device
            java.util.List<Sensor> devSensors = sensorRepository.findByDevice_Zone_Id(zoneId).stream()
                    .filter(s -> s.getDevice().getId().equals(d.getId()))
                    .collect(Collectors.toList());
            java.time.LocalDateTime latestTs = devSensors.stream()
                    .map(s -> metricsService.getReadings(s.getId(), now.minusHours(24), now))
                    .flatMap(java.util.Collection::stream)
                    .map(r -> r.getTs())
                    .max(java.util.Comparator.naturalOrder())
                    .orElse(null);
            String status = (latestTs != null && latestTs.isAfter(now.minusHours(1))) ? "online" : "offline";
            String updatedAt = latestTs != null ? latestTs.toString() : "";
            return new DeviceSummary(d.getId(), d.getName(), status, updatedAt);
        }).collect(Collectors.toList());
    }

    @GetMapping("")
    public java.util.List<ZoneSummary> listZones() {
        return zoneRepository.findAll().stream()
                .map(z -> new ZoneSummary(z.getId(), z.getName(), z.getDescription()))
                .collect(java.util.stream.Collectors.toList());
    }
}