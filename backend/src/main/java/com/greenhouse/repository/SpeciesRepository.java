package com.greenhouse.repository;

import com.greenhouse.model.Species;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpeciesRepository extends JpaRepository<Species, Long> {
    java.util.List<Species> findByDevice_Id(Long deviceId);
    void deleteByDevice_Id(Long deviceId);
}