package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "farmer")
@Getter @Setter
public class Farmer extends BaseEntity {
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, unique = true, length = 15) private String mobile;
    @Column(nullable = false) private String passwordHash;
    private String village;
    private String district;
    private String state;
    @Column(nullable = false, length = 5) private String preferredLanguage = "en";
    /** Voice recordings are NOT stored by this app; flag kept so consent can be honoured if that changes. */
    private boolean consentToStoreRecordings = false;
}
