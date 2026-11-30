package com.krishimitra.repository;

import com.krishimitra.entity.Farm;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FarmRepository extends JpaRepository<Farm, Long> {
    @EntityGraph(attributePaths = "crops")
    List<Farm> findByFarmerIdOrderByCreatedAtAsc(Long farmerId);
    Optional<Farm> findByIdAndFarmerId(Long id, Long farmerId);
}
