package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Cached upstream weather payload so the app can show last-known data (clearly marked stale) if the API is down. */
@Entity @Table(name = "weather_record", indexes = @Index(name = "idx_weather_key", columnList = "locationKey, createdAt"))
@Getter @Setter
public class WeatherRecord extends BaseEntity {
    @Column(nullable = false) private String locationKey;
    @Column(columnDefinition = "TEXT", nullable = false) private String payload;
    private String source;
}
