package com.greenhouse.service;

import com.greenhouse.model.SensorReading;
import com.greenhouse.model.Sensor;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.repository.SensorReadingRepository;
import com.greenhouse.dto.LatestMetricDto;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MetricsService {
    private final SensorReadingRepository sensorReadingRepository;
    private final SensorRepository sensorRepository;

    public MetricsService(SensorReadingRepository sensorReadingRepository, SensorRepository sensorRepository) {
        this.sensorReadingRepository = sensorReadingRepository;
        this.sensorRepository = sensorRepository;
    }

    public List<LatestMetricDto> getLatestMetricsByZone(Long zoneId) {
        // Pure JPA: latest per sensor, grouped by metric
        List<Sensor> sensors = sensorRepository.findByDevice_Zone_Id(zoneId);
        Map<String, LatestMetricDto> latest = sensors.stream()
                .map(s -> {
                    SensorReading r = sensorReadingRepository.findTopBySensor_IdOrderByTsDesc(s.getId());
                    if (r == null) return null;
                    return new LatestMetricDto(s.getMetric(), r.getValue(), r.getTs());
                })
                .filter(p -> p != null)
                .collect(Collectors.toMap(LatestMetricDto::getMetric, p -> p, (a,b) -> a));
        return latest.values().stream().collect(Collectors.toList());
    }

    public List<LatestMetricDto> getLatestMetricsByDevice(Long deviceId) {
        List<Sensor> sensors = sensorRepository.findByDevice_Id(deviceId);
        Map<String, LatestMetricDto> latest = sensors.stream()
                .map(s -> {
                    SensorReading r = sensorReadingRepository.findTopBySensor_IdOrderByTsDesc(s.getId());
                    if (r == null) return null;
                    return new LatestMetricDto(s.getMetric(), r.getValue(), r.getTs());
                })
                .filter(p -> p != null)
                .collect(Collectors.toMap(LatestMetricDto::getMetric, p -> p, (a,b) -> a));
        return latest.values().stream().collect(Collectors.toList());
    }

    public List<SensorReading> getReadings(Long sensorId, LocalDateTime from, LocalDateTime to) {
        return sensorReadingRepository.findBySensor_IdAndTsBetweenOrderByTsAsc(sensorId, from, to);
    }

    public List<SensorReadingRepository.BucketProjection> getBucketedReadings(Long sensorId, LocalDateTime from, LocalDateTime to, int bucketSeconds) {
        return sensorReadingRepository.findBucketedReadings(sensorId, from, to, bucketSeconds);
    }
}