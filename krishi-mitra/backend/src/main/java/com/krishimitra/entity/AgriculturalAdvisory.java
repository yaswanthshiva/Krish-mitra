package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "agricultural_advisory", indexes = @Index(name = "idx_adv_farmer", columnList = "farmer_id, createdAt"))
@Getter @Setter
public class AgriculturalAdvisory extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "farmer_id")
    private Farmer farmer;
    private String crop;
    @Column(nullable = false) private String title;
    @Column(columnDefinition = "TEXT", nullable = false) private String body;
    private String source;
}
