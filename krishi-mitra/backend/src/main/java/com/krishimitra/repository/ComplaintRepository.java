package com.krishimitra.repository;

import com.krishimitra.entity.FarmerComplaint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<FarmerComplaint, Long> {
    List<FarmerComplaint> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
}
