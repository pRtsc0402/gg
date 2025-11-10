package com.greenhouse.repository;

import com.greenhouse.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    java.util.List<com.greenhouse.model.Device> findByZone_Id(Long zoneId);

    // Eagerly load zone to avoid LazyInitializationException when open-in-view is disabled
    @Query("select d from Device d left join fetch d.zone")
    java.util.List<Device> findAllWithZone();
}