package com.greenhouse.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "species")
public class Species {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    @JsonIgnore
    private Device device;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(length = 255)
    private String imageUrl;

    // species type/category (e.g., plant/animal/fungi/other)
    @Column(name = "type", length = 32)
    private String type;

    // suitability ranges
    private Double tempMin; // °C
    private Double tempMax; // °C
    private Double soilMoistureMin; // %
    private Double soilMoistureMax; // %

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Device getDevice() { return device; }
    public void setDevice(Device device) { this.device = device; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Double getTempMin() { return tempMin; }
    public void setTempMin(Double tempMin) { this.tempMin = tempMin; }
    public Double getTempMax() { return tempMax; }
    public void setTempMax(Double tempMax) { this.tempMax = tempMax; }
    public Double getSoilMoistureMin() { return soilMoistureMin; }
    public void setSoilMoistureMin(Double soilMoistureMin) { this.soilMoistureMin = soilMoistureMin; }
    public Double getSoilMoistureMax() { return soilMoistureMax; }
    public void setSoilMoistureMax(Double soilMoistureMax) { this.soilMoistureMax = soilMoistureMax; }
}