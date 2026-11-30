package com.krishimitra.repository;

import com.krishimitra.entity.WeatherRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WeatherRecordRepository extends JpaRepository<WeatherRecord, Long> {
    Optional<WeatherRecord> findFirstByLocationKeyOrderByCreatedAtDesc(String locationKey);
}
