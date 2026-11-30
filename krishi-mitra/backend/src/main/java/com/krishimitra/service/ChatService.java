package com.krishimitra.service;

import com.krishimitra.agent.AgentContext;
import com.krishimitra.agent.MasterOrchestrator;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.common.NotFoundException;
import com.krishimitra.dto.Dtos.ChatRequest;
import com.krishimitra.dto.Dtos.ChatResponse;
import com.krishimitra.entity.Conversation;
import com.krishimitra.entity.ConversationMessage;
import com.krishimitra.entity.Farmer;
import com.krishimitra.repository.ConversationMessageRepository;
import com.krishimitra.repository.ConversationRepository;
import com.krishimitra.repository.FarmerRepository;
import com.krishimitra.service.TranslationService.Translated;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * The text pipeline: farmer language -> English -> orchestrator/agents -> validated English -> farmer language.
 * (Speech-to-text happens before this call and text-to-speech after it, in VoiceController.)
 * Not @Transactional on purpose: external calls must not hold a database connection.
 */
@Service
@Slf4j
public class ChatService {
    private final FarmerRepository farmers;
    private final ConversationRepository convs;
    private final ConversationMessageRepository msgs;
    private final ContextBuilder contextBuilder;
    private final TranslationService translation;
    private final MasterOrchestrator orchestrator;

    public ChatService(FarmerRepository farmers, ConversationRepository convs, ConversationMessageRepository msgs,
                       ContextBuilder contextBuilder, TranslationService translation, MasterOrchestrator orchestrator) {
        this.farmers = farmers; this.convs = convs; this.msgs = msgs; this.contextBuilder = contextBuilder;
        this.translation = translation; this.orchestrator = orchestrator;
    }

    public ChatResponse chat(Long farmerId, ChatRequest req) {
        Farmer farmer = farmers.findById(farmerId).orElseThrow(() -> new NotFoundException("Farmer not found"));
        String lang = LanguageUtil.normalize(req.language() != null && !req.language().isBlank() ? req.language() : farmer.getPreferredLanguage());

        Conversation conv = null;
        List<String> history = new ArrayList<>();
        if (req.conversationId() != null) {
            conv = convs.findByIdAndFarmerId(req.conversationId(), farmerId).orElseThrow(() -> new NotFoundException("Conversation not found"));
            history = history(conv.getId());
        }

        String english = req.text().trim();
        if (!lang.equals("en")) {
            Translated t = translation.translate(english, lang, "en");
            if (!t.ok()) throw new ExternalServiceException("Translation", "I could not translate your question right now. Please try again, or type it in English.");
            english = t.text();
        }

        AgentContext.Profile profile = contextBuilder.profile(farmerId);
        MasterOrchestrator.Result r = orchestrator.handle(english, history, profile);

        List<String> warnings = new ArrayList<>(r.warnings());
        Translated out = translation.translate(r.answerEnglish(), "en", lang);
        String answer = out.ok() ? out.text() : r.answerEnglish();
        if (!out.ok()) warnings.add("Could not translate the answer into " + LanguageUtil.displayName(lang) + "; showing English.");

        if (conv == null) {
            conv = new Conversation();
            conv.setFarmer(farmers.getReferenceById(farmerId));
            String t = req.text().trim();
            conv.setTitle(t.length() > 60 ? t.substring(0, 60) + "…" : t);
        }
        conv.setLanguage(lang);
        conv = convs.save(conv);

        String agentsUsed = String.join(",", r.statuses().stream().map(s -> s.agent()).toList());
        save(conv, "USER", req.text().trim(), english, r.analysis().intent(), agentsUsed, false);
        save(conv, "ASSISTANT", answer, r.answerEnglish(), r.analysis().intent(), agentsUsed, r.simulated());

        return new ChatResponse(conv.getId(), lang, english, answer, r.answerEnglish(), r.analysis().intent(), r.statuses(),
                r.sources(), r.simulated(), out.ok(), warnings);
    }

    private void save(Conversation c, String role, String content, String english, String intent, String agents, boolean sim) {
        ConversationMessage m = new ConversationMessage();
        m.setConversation(c); m.setRole(role); m.setContent(content); m.setEnglishContent(english);
        m.setIntent(intent); m.setAgentsUsed(agents.length() > 290 ? agents.substring(0, 290) : agents); m.setSimulatedData(sim);
        msgs.save(m);
    }

    /** Last few turns (in English) used as conversation memory. */
    private List<String> history(Long convId) {
        List<ConversationMessage> all = msgs.findByConversationIdOrderByCreatedAtAscIdAsc(convId);
        List<ConversationMessage> tail = all.subList(Math.max(0, all.size() - 6), all.size());
        return tail.stream().map(m -> (m.getRole().equals("USER") ? "Farmer: " : "Assistant: ")
                + (m.getEnglishContent() != null ? m.getEnglishContent() : m.getContent())).toList();
    }
}
