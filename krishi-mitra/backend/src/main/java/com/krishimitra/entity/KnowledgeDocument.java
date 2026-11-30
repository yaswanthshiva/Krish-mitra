package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** One source document in the RAG knowledge base. Crop is a code (PADDY, COTTON, ... or GENERAL). */
@Entity @Table(name = "knowledge_document", indexes = @Index(name = "idx_kd_crop_cat", columnList = "crop, category"))
@Getter @Setter
public class KnowledgeDocument extends BaseEntity {
    @Column(nullable = false) private String title;
    @Column(nullable = false) private String sourceOrg;
    private LocalDate publicationDate;
    @Column(nullable = false, length = 30) private String crop = "GENERAL";
    @Column(nullable = false, length = 30) private String category;   // DISEASE_PEST|NUTRIENT|MANAGEMENT|IRRIGATION|WEATHER|SCHEME
    private String docReference;
    private String sourceUrl;
    @Column(columnDefinition = "TEXT", nullable = false) private String content;
}
