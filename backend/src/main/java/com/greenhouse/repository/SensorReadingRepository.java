package com.greenhouse.repository;

import com.greenhouse.model.SensorReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SensorReadingRepository extends JpaRepository<SensorReading, Long> {

    List<SensorReading> findBySensor_IdAndTsBetweenOrderByTsAsc(Long sensorId, LocalDateTime from, LocalDateTime to);

    SensorReading findTopBySensor_IdOrderByTsDesc(Long sensorId);

    void deleteBySensor_Id(Long sensorId);

    interface LatestMetricProjection {
        String getMetric();
        Double getValue();
        LocalDateTime getTs();
    }

    @Query(value = "SELECT s.metric AS metric, r.value AS value, r.ts AS ts " +
            "FROM sensors s " +
            "JOIN devices d ON s.device_id = d.id " +
            "JOIN (SELECT sensor_id, MAX(ts) AS ts FROM sensor_readings GROUP BY sensor_id) latest ON latest.sensor_id = s.id " +
            "JOIN sensor_readings r ON r.sensor_id = s.id AND r.ts = latest.ts " +
            "WHERE d.zone_id = :zoneId", nativeQuery = true)
    List<LatestMetricProjection> findLatestByZoneId(@Param("zoneId") Long zoneId);

    interface BucketProjection {
        LocalDateTime getBucketStart();
        Double getAvgValue();
    }

    @Query(value = "SELECT FROM_UNIXTIME(FLOOR(UNIX_TIMESTAMP(r.ts)/:bucketSeconds)*:bucketSeconds) AS bucketStart, " +
            "AVG(r.value) AS avgValue " +
            "FROM sensor_readings r " +
            "WHERE r.sensor_id = :sensorId AND r.ts BETWEEN :from AND :to " +
            "GROUP BY bucketStart " +
            "ORDER BY bucketStart", nativeQuery = true)
    List<BucketProjection> findBucketedReadings(@Param("sensorId") Long sensorId,
                                               @Param("from") LocalDateTime from,
                                               @Param("to") LocalDateTime to,
                                               @Param("bucketSeconds") int bucketSeconds);

    interface ZoneAvgProjection {
        Long getZoneId();
        String getZoneName();
        Double getAvgTemp();
        Double getAvgHum();
        Double getAvgSoil();
    }

    @Query(value = "SELECT z.id AS zoneId, z.name AS zoneName, " +
            "AVG(CASE WHEN s.metric='temperature' THEN r.value END) AS avgTemp, " +
            "AVG(CASE WHEN s.metric='humidity' THEN r.value END) AS avgHum, " +
            "AVG(CASE WHEN s.metric='soil_moisture' THEN r.value END) AS avgSoil " +
            "FROM zones z " +
            "JOIN devices d ON d.zone_id = z.id " +
            "JOIN sensors s ON s.device_id = d.id " +
            "JOIN sensor_readings r ON r.sensor_id = s.id " +
            "WHERE r.ts BETWEEN :from AND :to " +
            "GROUP BY z.id, z.name", nativeQuery = true)
    List<ZoneAvgProjection> findZoneAverages(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}