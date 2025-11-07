package com.greenhouse.dto;

public class SpeciesHintDto {
    private Long speciesId;
    private String name;

    private Double currentTemp;
    private Double tempMin;
    private Double tempMax;
    private String tempStatus; // ok/low/high/unknown
    private String tempMessage;

    private Double currentMoisture; // use soil_moisture metric
    private Double moistureMin;
    private Double moistureMax;
    private String moistureStatus; // ok/low/high/unknown
    private String moistureMessage;

    public SpeciesHintDto(Long speciesId, String name,
                          Double currentTemp, Double tempMin, Double tempMax, String tempStatus, String tempMessage,
                          Double currentMoisture, Double moistureMin, Double moistureMax, String moistureStatus, String moistureMessage) {
        this.speciesId = speciesId;
        this.name = name;
        this.currentTemp = currentTemp;
        this.tempMin = tempMin;
        this.tempMax = tempMax;
        this.tempStatus = tempStatus;
        this.tempMessage = tempMessage;
        this.currentMoisture = currentMoisture;
        this.moistureMin = moistureMin;
        this.moistureMax = moistureMax;
        this.moistureStatus = moistureStatus;
        this.moistureMessage = moistureMessage;
    }

    public Long getSpeciesId() { return speciesId; }
    public String getName() { return name; }
    public Double getCurrentTemp() { return currentTemp; }
    public Double getTempMin() { return tempMin; }
    public Double getTempMax() { return tempMax; }
    public String getTempStatus() { return tempStatus; }
    public String getTempMessage() { return tempMessage; }
    public Double getCurrentMoisture() { return currentMoisture; }
    public Double getMoistureMin() { return moistureMin; }
    public Double getMoistureMax() { return moistureMax; }
    public String getMoistureStatus() { return moistureStatus; }
    public String getMoistureMessage() { return moistureMessage; }
}