package com.greenhouse.controller;

import com.greenhouse.model.Device;
import com.greenhouse.model.Zone;
import com.greenhouse.model.Species;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.repository.ZoneRepository;
import com.greenhouse.repository.SpeciesRepository;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.repository.SensorReadingRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import com.greenhouse.dto.DeviceDto;
import com.greenhouse.dto.SpeciesDto;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class DeviceController {
    private final DeviceRepository deviceRepository;
    private final ZoneRepository zoneRepository;
    private final SpeciesRepository speciesRepository;
    private final SensorRepository sensorRepository;
    private final SensorReadingRepository sensorReadingRepository;

    public DeviceController(DeviceRepository deviceRepository, ZoneRepository zoneRepository, SpeciesRepository speciesRepository, SensorRepository sensorRepository, SensorReadingRepository sensorReadingRepository) {
        this.deviceRepository = deviceRepository;
        this.zoneRepository = zoneRepository;
        this.speciesRepository = speciesRepository;
        this.sensorRepository = sensorRepository;
        this.sensorReadingRepository = sensorReadingRepository;
    }

    // ---- Device CRUD under Zone ----
    @PostMapping("/zones/{zoneId}/devices")
    public ResponseEntity<?> createDevice(@PathVariable Long zoneId, @RequestBody Device payload) {
        Optional<Zone> zoneOpt = zoneRepository.findById(zoneId);
        if (zoneOpt.isEmpty()) return ResponseEntity.notFound().build();
        Device d = new Device();
        d.setZone(zoneOpt.get());
        d.setName(payload.getName());
        d.setModel(payload.getModel());
        d.setSerialNo(payload.getSerialNo());
        d.setIsActive(payload.getIsActive() != null ? payload.getIsActive() : Boolean.TRUE);
        deviceRepository.save(d);
        return ResponseEntity.ok(new DeviceDto(d.getId(), d.getName(), d.getModel(), d.getSerialNo(), d.getIsActive()));
    }

    @PutMapping("/devices/{deviceId}")
    public ResponseEntity<?> updateDevice(@PathVariable Long deviceId, @RequestBody Device payload) {
        Optional<Device> devOpt = deviceRepository.findById(deviceId);
        if (devOpt.isEmpty()) return ResponseEntity.notFound().build();
        Device d = devOpt.get();
        if (payload.getName() != null) d.setName(payload.getName());
        if (payload.getModel() != null) d.setModel(payload.getModel());
        if (payload.getSerialNo() != null) d.setSerialNo(payload.getSerialNo());
        if (payload.getIsActive() != null) d.setIsActive(payload.getIsActive());
        deviceRepository.save(d);
        return ResponseEntity.ok(new DeviceDto(d.getId(), d.getName(), d.getModel(), d.getSerialNo(), d.getIsActive()));
    }

    @DeleteMapping("/devices/{deviceId}")
    @Transactional
    public ResponseEntity<?> deleteDevice(@PathVariable Long deviceId) {
        Optional<Device> devOpt = deviceRepository.findById(deviceId);
        if (devOpt.isEmpty()) return ResponseEntity.notFound().build();

        // 删除物种
        List<Species> species = speciesRepository.findByDevice_Id(deviceId);
        if (!species.isEmpty()) {
            speciesRepository.deleteAll(species);
        }

        // 删除传感器及其读数
        List<com.greenhouse.model.Sensor> sensors = sensorRepository.findByDevice_Id(deviceId);
        for (com.greenhouse.model.Sensor s : sensors) {
            sensorReadingRepository.deleteBySensor_Id(s.getId());
        }
        if (!sensors.isEmpty()) {
            sensorRepository.deleteAll(sensors);
        }

        // 最后删除设备
        deviceRepository.deleteById(deviceId);
        return ResponseEntity.noContent().build();
    }

    // ---- Species CRUD under Device ----
    @GetMapping("/devices/{deviceId}/species")
    public ResponseEntity<List<SpeciesDto>> listSpecies(@PathVariable Long deviceId) {
        if (!deviceRepository.existsById(deviceId)) return ResponseEntity.notFound().build();
        List<SpeciesDto> list = speciesRepository.findByDevice_Id(deviceId).stream()
                .map(s -> new SpeciesDto(s.getId(), s.getName(), s.getDescription(), s.getImageUrl()))
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/devices/{deviceId}/species")
    public ResponseEntity<?> createSpecies(@PathVariable Long deviceId, @RequestBody Species payload) {
        Optional<Device> devOpt = deviceRepository.findById(deviceId);
        if (devOpt.isEmpty()) return ResponseEntity.notFound().build();
        Species s = new Species();
        s.setDevice(devOpt.get());
        s.setName(payload.getName());
        s.setDescription(payload.getDescription());
        s.setImageUrl(payload.getImageUrl());
        speciesRepository.save(s);
        return ResponseEntity.ok(new SpeciesDto(s.getId(), s.getName(), s.getDescription(), s.getImageUrl()));
    }

    @PutMapping("/devices/{deviceId}/species/{speciesId}")
    public ResponseEntity<?> updateSpecies(@PathVariable Long deviceId, @PathVariable Long speciesId, @RequestBody Species payload) {
        Optional<Species> sOpt = speciesRepository.findById(speciesId);
        if (sOpt.isEmpty()) return ResponseEntity.notFound().build();
        Species s = sOpt.get();
        if (!s.getDevice().getId().equals(deviceId)) return ResponseEntity.badRequest().body("Device mismatch");
        if (payload.getName() != null) s.setName(payload.getName());
        if (payload.getDescription() != null) s.setDescription(payload.getDescription());
        if (payload.getImageUrl() != null) s.setImageUrl(payload.getImageUrl());
        speciesRepository.save(s);
        return ResponseEntity.ok(new SpeciesDto(s.getId(), s.getName(), s.getDescription(), s.getImageUrl()));
    }

    @DeleteMapping("/devices/{deviceId}/species/{speciesId}")
    public ResponseEntity<?> deleteSpecies(@PathVariable Long deviceId, @PathVariable Long speciesId) {
        Optional<Species> sOpt = speciesRepository.findById(speciesId);
        if (sOpt.isEmpty()) return ResponseEntity.notFound().build();
        Species s = sOpt.get();
        if (!s.getDevice().getId().equals(deviceId)) return ResponseEntity.badRequest().body("Device mismatch");
        speciesRepository.deleteById(speciesId);
        return ResponseEntity.noContent().build();
    }
}