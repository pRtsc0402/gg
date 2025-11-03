package com.greenhouse.controller;

import com.greenhouse.model.SensorReading;
import com.greenhouse.repository.SensorReadingRepository;
import com.greenhouse.service.MetricsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/sensors")
@CrossOrigin(origins = "http://localhost:5173")
public class SensorController {
    private final MetricsService metricsService;

    public SensorController(MetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @GetMapping("/{sensorId}/readings")
    public Object getReadings(
            @PathVariable Long sensorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String bucket
    ) {
        LocalDateTime defaultTo = LocalDateTime.now();
        LocalDateTime defaultFrom = defaultTo.minusHours(24);
        LocalDateTime start = from != null ? from : defaultFrom;
        LocalDateTime end = to != null ? to : defaultTo;

        if (bucket != null && !bucket.isBlank()) {
            int seconds = parseBucketSeconds(bucket);
            return metricsService.getBucketedReadings(sensorId, start, end, seconds);
        }
        List<SensorReading> readings = metricsService.getReadings(sensorId, start, end);
        return readings;
    }

    private int parseBucketSeconds(String bucket) {
        bucket = bucket.trim().toLowerCase();
        if (bucket.endsWith("ms")) return Math.max(1, Integer.parseInt(bucket.replace("ms", "")) / 1000);
        if (bucket.endsWith("s")) return Integer.parseInt(bucket.replace("s", ""));
        if (bucket.endsWith("m")) return Integer.parseInt(bucket.replace("m", "")) * 60;
        if (bucket.endsWith("h")) return Integer.parseInt(bucket.replace("h", "")) * 3600;
        // default minutes
        return 300; // 5m
    }
}