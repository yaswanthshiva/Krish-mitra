package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "farmer_complaint")
@Getter @Setter
public class FarmerComplaint extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "farmer_id")
    private Farmer farmer;
    @Column(nullable = false) private String subject;
    @Column(columnDefinition = "TEXT", nullable = false) private String description;
    @Column(nullable = false, length = 20) private String status = "OPEN";
}
