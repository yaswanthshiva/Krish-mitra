package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "government_scheme")
@Getter @Setter
public class GovernmentScheme extends BaseEntity {
    @Column(nullable = false, unique = true) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(columnDefinition = "TEXT") private String eligibility;
    @Column(columnDefinition = "TEXT") private String documents;
    @Column(columnDefinition = "TEXT") private String applicationProcess;
    private String officialUrl;
}
