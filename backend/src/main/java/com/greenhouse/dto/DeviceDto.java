package com.greenhouse.dto;

public class DeviceDto {
    public Long id;
    public String name;
    public String model;
    public String serialNo;
    public Boolean isActive;

    public DeviceDto(Long id, String name, String model, String serialNo, Boolean isActive) {
        this.id = id;
        this.name = name;
        this.model = model;
        this.serialNo = serialNo;
        this.isActive = isActive;
    }
}