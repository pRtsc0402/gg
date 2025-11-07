package com.greenhouse.controller;

import com.greenhouse.model.Device;
import com.greenhouse.model.Species;
import com.greenhouse.dto.LatestMetricDto;
import com.greenhouse.dto.SpeciesHintDto;
import com.greenhouse.service.MetricsService;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.repository.SpeciesRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/")
public class SpeciesController {
    private final SpeciesRepository speciesRepository;
    private final DeviceRepository deviceRepository;
    private final MetricsService metricsService;

    public SpeciesController(SpeciesRepository speciesRepository, DeviceRepository deviceRepository, MetricsService metricsService) {
        this.speciesRepository = speciesRepository;
        this.deviceRepository = deviceRepository;
        this.metricsService = metricsService;
    }

    @GetMapping("/devices/{deviceId}/species")
    public ResponseEntity<List<Species>> list(@PathVariable Long deviceId) {
        return ResponseEntity.ok(speciesRepository.findByDevice_Id(deviceId));
    }

    @GetMapping("/devices/{deviceId}/species/hints")
    public ResponseEntity<?> hints(@PathVariable Long deviceId) {
        Device device = deviceRepository.findById(deviceId).orElse(null);
        if (device == null) return ResponseEntity.notFound().build();
        java.util.List<LatestMetricDto> latest = metricsService.getLatestMetricsByDevice(deviceId);
        java.util.Map<String, Double> byMetric = latest.stream().collect(java.util.stream.Collectors.toMap(LatestMetricDto::getMetric, LatestMetricDto::getValue, (a,b)->a));
        Double currTemp = byMetric.get("temperature");
        Double currMoisture = byMetric.get("soil_moisture"); // use soil moisture as humidity context

        java.util.List<Species> species = speciesRepository.findByDevice_Id(deviceId);
        java.util.List<SpeciesHintDto> result = species.stream().map(s -> {
            // Temperature advice
            String tStatus = "unknown";
            String tMsg = "暂无温度数据";
            if (currTemp != null && (s.getTempMin() != null || s.getTempMax() != null)) {
                if (s.getTempMin() != null && currTemp < s.getTempMin()) {
                    tStatus = "low";
                    tMsg = String.format("当前温度 %.1f°C 低于适宜下限 %.1f°C，建议升温", currTemp, s.getTempMin());
                } else if (s.getTempMax() != null && currTemp > s.getTempMax()) {
                    tStatus = "high";
                    tMsg = String.format("当前温度 %.1f°C 高于适宜上限 %.1f°C，注意降温", currTemp, s.getTempMax());
                } else {
                    tStatus = "ok";
                    tMsg = String.format("当前温度 %.1f°C 处于适宜范围", currTemp);
                }
            }

            // Moisture advice (soil moisture used)
            String mStatus = "unknown";
            String mMsg = "暂无湿度/土壤湿度数据";
            if (currMoisture != null && (s.getSoilMoistureMin() != null || s.getSoilMoistureMax() != null)) {
                if (s.getSoilMoistureMin() != null && currMoisture < s.getSoilMoistureMin()) {
                    mStatus = "low";
                    mMsg = String.format("当前土壤湿度 %.1f%% 低于适宜下限 %.1f%%，建议适当浇水", currMoisture, s.getSoilMoistureMin());
                } else if (s.getSoilMoistureMax() != null && currMoisture > s.getSoilMoistureMax()) {
                    mStatus = "high";
                    mMsg = String.format("当前土壤湿度 %.1f%% 高于适宜上限 %.1f%%，注意控水", currMoisture, s.getSoilMoistureMax());
                } else {
                    mStatus = "ok";
                    mMsg = String.format("当前土壤湿度 %.1f%% 处于适宜范围", currMoisture);
                }
            }

            return new SpeciesHintDto(
                    s.getId(), s.getName(),
                    currTemp, s.getTempMin(), s.getTempMax(), tStatus, tMsg,
                    currMoisture, s.getSoilMoistureMin(), s.getSoilMoistureMax(), mStatus, mMsg
            );
        }).collect(java.util.stream.Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/devices/{deviceId}/species")
    public ResponseEntity<?> create(@PathVariable Long deviceId, @RequestBody Map<String, Object> payload) {
        Device device = deviceRepository.findById(deviceId).orElse(null);
        if (device == null) return ResponseEntity.notFound().build();
        Species s = new Species();
        s.setDevice(device);
        s.setName((String) payload.getOrDefault("name", "Unnamed"));
        s.setDescription((String) payload.get("description"));
        s.setImageUrl((String) payload.get("imageUrl"));
        // type/category
        s.setType(asString(payload.get("type")));
        // suitability
        s.setTempMin(asDouble(payload.get("tempMin")));
        s.setTempMax(asDouble(payload.get("tempMax")));
        s.setSoilMoistureMin(asDouble(payload.get("soilMoistureMin")));
        s.setSoilMoistureMax(asDouble(payload.get("soilMoistureMax")));
        speciesRepository.save(s);
        return ResponseEntity.ok(s);
    }

    @PutMapping("/devices/{deviceId}/species/{speciesId}")
    public ResponseEntity<?> update(@PathVariable Long deviceId, @PathVariable Long speciesId, @RequestBody Map<String, Object> payload) {
        Species s = speciesRepository.findById(speciesId).orElse(null);
        if (s == null) return ResponseEntity.notFound().build();
        if (!s.getDevice().getId().equals(deviceId)) return ResponseEntity.status(409).body("device mismatch");
        if (payload.containsKey("name")) s.setName((String) payload.get("name"));
        if (payload.containsKey("description")) s.setDescription((String) payload.get("description"));
        if (payload.containsKey("imageUrl")) s.setImageUrl((String) payload.get("imageUrl"));
        if (payload.containsKey("type")) s.setType(asString(payload.get("type")));
        if (payload.containsKey("tempMin")) s.setTempMin(asDouble(payload.get("tempMin")));
        if (payload.containsKey("tempMax")) s.setTempMax(asDouble(payload.get("tempMax")));
        if (payload.containsKey("soilMoistureMin")) s.setSoilMoistureMin(asDouble(payload.get("soilMoistureMin")));
        if (payload.containsKey("soilMoistureMax")) s.setSoilMoistureMax(asDouble(payload.get("soilMoistureMax")));
        speciesRepository.save(s);
        return ResponseEntity.ok(s);
    }

    @DeleteMapping("/devices/{deviceId}/species/{speciesId}")
    public ResponseEntity<?> delete(@PathVariable Long deviceId, @PathVariable Long speciesId) {
        if (!speciesRepository.existsById(speciesId)) return ResponseEntity.notFound().build();
        Species s = speciesRepository.findById(speciesId).orElse(null);
        if (s == null) return ResponseEntity.notFound().build();
        if (!s.getDevice().getId().equals(deviceId)) return ResponseEntity.status(409).body("device mismatch");
        speciesRepository.deleteById(speciesId);
        return ResponseEntity.ok().build();
    }

    private Double asDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).doubleValue();
        try {
            return Double.parseDouble(v.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private String asString(Object v) {
        if (v == null) return null;
        String s = v.toString();
        s = s.trim();
        return s.isEmpty() ? null : s;
    }
}