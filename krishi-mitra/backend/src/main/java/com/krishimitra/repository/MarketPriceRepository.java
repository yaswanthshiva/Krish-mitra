package com.krishimitra.repository;

import com.krishimitra.entity.MarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {
    boolean existsByCommodityAndMarketAndReportedDate(String commodity, String market, String reportedDate);
    List<MarketPrice> findTop30ByCommodityIgnoreCaseOrderByCreatedAtDesc(String commodity);
}
