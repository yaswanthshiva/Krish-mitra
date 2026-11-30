package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity @Table(name = "crop", indexes = @Index(name = "idx_crop_farm", columnList = "farm_id"))
@Getter @Setter
public class Crop extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "farm_id")
    private Farm farm;
    @Column(nullable = false, length = 60) private String name;
    private String variety;
    private String growthStage;
    private LocalDate sowingDate;
}
