package com.greenhouse.controller;

import com.greenhouse.model.SensorReading;
import com.greenhouse.repository.SensorReadingRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

class BucketDto {
    public String bucketStart;
    public Double avgValue;
    public BucketDto(String bucketStart, Double avgValue) { this.bucketStart = bucketStart; this.avgValue = avgValue; }
}

@RestController
@RequestMapping("/sensors")
public class SensorController {
    private final SensorReadingRepository sensorReadingRepository;

    public SensorController(SensorReadingRepository sensorReadingRepository) {
        this.sensorReadingRepository = sensorReadingRepository;
    }

    @GetMapping("/{sensorId}/readings")
    public ResponseEntity<?> getReadings(
            @PathVariable Long sensorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String bucket
    ) {
        if (bucket == null || bucket.isBlank()) {
            List<SensorReading> readings = sensorReadingRepository.findBySensor_IdAndTsBetweenOrderByTsAsc(sensorId, from, to);
            return ResponseEntity.ok(readings);
        }
        int bucketSeconds = parseBucket(bucket);
        List<SensorReadingRepository.BucketProjection> buckets = sensorReadingRepository.findBucketedReadings(sensorId, from, to, bucketSeconds);
        java.util.List<BucketDto> dto = new ArrayList<>();
        for (var b : buckets) {
            dto.add(new BucketDto(b.getBucketStart().toString(), b.getAvgValue()));
        }
        return ResponseEntity.ok(dto);
    }

    private int parseBucket(String bucket) {
        try {
            // If numeric provided, treat as seconds
            return Integer.parseInt(bucket);
        } catch (NumberFormatException ignored) {}
        // Support suffixes: s, m, h
        bucket = bucket.trim().toLowerCase();
        int multiplier = 1;
        if (bucket.endsWith("s")) { multiplier = 1; bucket = bucket.substring(0, bucket.length()-1); }
        else if (bucket.endsWith("m")) { multiplier = 60; bucket = bucket.substring(0, bucket.length()-1); }
        else if (bucket.endsWith("h")) { multiplier = 3600; bucket = bucket.substring(0, bucket.length()-1); }
        int value = 300; // default 5 minutes
        try { value = Integer.parseInt(bucket) * multiplier; } catch (NumberFormatException ignored) {}
        return Math.max(value, 1);
    }
}