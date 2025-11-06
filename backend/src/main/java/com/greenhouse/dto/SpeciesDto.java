package com.greenhouse.dto;

public class SpeciesDto {
    public Long id;
    public String name;
    public String description;
    public String imageUrl;

    public SpeciesDto(Long id, String name, String description, String imageUrl) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
    }
}