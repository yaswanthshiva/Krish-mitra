package com.krishimitra.repository;

import com.krishimitra.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    List<Conversation> findByFarmerIdOrderByUpdatedAtDesc(Long farmerId);
    Optional<Conversation> findByIdAndFarmerId(Long id, Long farmerId);
}
