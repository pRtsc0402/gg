package com.greenhouse.repository;

import com.greenhouse.model.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SensorRepository extends JpaRepository<Sensor, Long> {
    java.util.List<Sensor> findByDevice_Zone_Id(Long zoneId);
    java.util.List<Sensor> findByDevice_Zone_IdAndMetric(Long zoneId, String metric);
    java.util.List<Sensor> findByDevice_Id(Long deviceId);

    @Query("select s from Sensor s where s.device.zone.id = :zoneId and s.metric in :metrics")
    java.util.List<Sensor> findByZoneIdAndMetrics(@Param("zoneId") Long zoneId,
                                                 @Param("metrics") java.util.List<String> metrics);
}