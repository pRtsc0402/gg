package com.greenhouse.controller;

import com.greenhouse.repository.SensorReadingRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/monitor")
@CrossOrigin(origins = "http://localhost:5173")
public class MonitorController {
    private final SensorReadingRepository sensorReadingRepository;

    public MonitorController(SensorReadingRepository sensorReadingRepository) {
        this.sensorReadingRepository = sensorReadingRepository;
    }

    @GetMapping("/avg-by-zone")
    public List<SensorReadingRepository.ZoneAvgProjection> avgByZone(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        LocalDateTime defaultTo = LocalDateTime.now();
        LocalDateTime defaultFrom = defaultTo.minusHours(24);
        return sensorReadingRepository.findZoneAverages(from != null ? from : defaultFrom, to != null ? to : defaultTo);
    }
}