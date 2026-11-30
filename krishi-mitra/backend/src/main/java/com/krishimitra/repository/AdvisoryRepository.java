package com.krishimitra.repository;

import com.krishimitra.entity.AgriculturalAdvisory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AdvisoryRepository extends JpaRepository<AgriculturalAdvisory, Long> {
    List<AgriculturalAdvisory> findTop10ByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    Optional<AgriculturalAdvisory> findFirstByFarmerIdAndTitleOrderByCreatedAtDesc(Long farmerId, String title);
}
