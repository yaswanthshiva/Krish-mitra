package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "market_price", indexes = @Index(name = "idx_price_lookup", columnList = "commodity, market, reportedDate"))
@Getter @Setter
public class MarketPrice extends BaseEntity {
    @Column(nullable = false) private String commodity;
    private String variety;
    @Column(nullable = false) private String market;
    private String district;
    private String state;
    private Double minPrice;
    private Double maxPrice;
    private Double modalPrice;
    @Column(nullable = false) private String reportedDate;   // as reported by source (dd/MM/yyyy)
    private String source;
}
