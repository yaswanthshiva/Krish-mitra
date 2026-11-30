package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "farm", indexes = @Index(name = "idx_farm_farmer", columnList = "farmer_id"))
@Getter @Setter
public class Farm extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "farmer_id")
    private Farmer farmer;
    @Column(nullable = false, length = 100) private String name;
    private Double landAreaAcres;
    private String irrigationMethod;
    private String village;
    private String district;
    private Double latitude;
    private Double longitude;
    @OneToMany(mappedBy = "farm", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Crop> crops = new ArrayList<>();
}
