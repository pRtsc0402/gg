package com.greenhouse.repository;

import com.greenhouse.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    void deleteBySensor_Id(Long sensorId);
}