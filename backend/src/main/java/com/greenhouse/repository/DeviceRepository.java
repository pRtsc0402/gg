package com.greenhouse.repository;

import com.greenhouse.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    java.util.List<com.greenhouse.model.Device> findByZone_Id(Long zoneId);
}