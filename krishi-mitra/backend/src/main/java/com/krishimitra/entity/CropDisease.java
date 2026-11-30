package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Structured reference list of crop problems (optional curated data; free text lives in KnowledgeDocument). */
@Entity @Table(name = "crop_disease", indexes = @Index(name = "idx_disease_crop", columnList = "crop"))
@Getter @Setter
public class CropDisease extends BaseEntity {
    @Column(nullable = false) private String crop;
    @Column(nullable = false) private String name;
    @Column(columnDefinition = "TEXT") private String symptoms;
    @Column(columnDefinition = "TEXT") private String management;
    private String source;
}
