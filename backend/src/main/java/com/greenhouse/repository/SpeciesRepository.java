package com.greenhouse.repository;

import com.greenhouse.model.Species;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpeciesRepository extends JpaRepository<Species, Long> {
    List<Species> findByDevice_Id(Long deviceId);
}