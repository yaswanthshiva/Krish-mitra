package com.krishimitra.service;

import com.krishimitra.common.NotFoundException;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.entity.Conversation;
import com.krishimitra.repository.ConversationMessageRepository;
import com.krishimitra.repository.ConversationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConversationService {
    private final ConversationRepository convs;
    private final ConversationMessageRepository msgs;

    public ConversationService(ConversationRepository convs, ConversationMessageRepository msgs) { this.convs = convs; this.msgs = msgs; }

    public List<ConversationSummary> list(Long farmerId) {
        return convs.findByFarmerIdOrderByUpdatedAtDesc(farmerId).stream()
                .map(c -> new ConversationSummary(c.getId(), c.getTitle(), c.getLanguage(), c.getUpdatedAt())).toList();
    }

    public ConversationDetail get(Long farmerId, Long id) {
        Conversation c = convs.findByIdAndFarmerId(id, farmerId).orElseThrow(() -> new NotFoundException("Conversation not found"));
        List<MessageDto> m = msgs.findByConversationIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(x -> new MessageDto(x.getId(), x.getRole(), x.getContent(), x.getEnglishContent(), x.getIntent(), x.isSimulatedData(), x.getCreatedAt())).toList();
        return new ConversationDetail(c.getId(), c.getTitle(), c.getLanguage(), m);
    }

    @Transactional
    public void delete(Long farmerId, Long id) {
        Conversation c = convs.findByIdAndFarmerId(id, farmerId).orElseThrow(() -> new NotFoundException("Conversation not found"));
        convs.delete(c);
    }
}
