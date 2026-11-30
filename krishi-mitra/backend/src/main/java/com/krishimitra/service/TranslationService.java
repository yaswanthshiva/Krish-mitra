package com.krishimitra.service;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.integration.LlmClient;
import com.krishimitra.integration.SarvamClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Translation hub: Sarvam (Mayura) first, Claude as fallback. All agent logic stays in English. */
@Service
@Slf4j
public class TranslationService {
    public record Translated(String text, boolean ok, String provider) {}

    private final SarvamClient sarvam;
    private final LlmClient llm;

    public TranslationService(SarvamClient sarvam, LlmClient llm) { this.sarvam = sarvam; this.llm = llm; }

    public Translated translate(String text, String from, String to) {
        String f = LanguageUtil.normalize(from), t = LanguageUtil.normalize(to);
        if (text == null || text.isBlank() || f.equals(t)) return new Translated(text, true, "none");
        if (sarvam.configured()) {
            try { return new Translated(sarvam.translate(text, f, t), true, "sarvam"); }
            catch (ExternalServiceException e) { log.warn("Sarvam translation failed, trying Claude: {}", e.getMessage()); }
        }
        if (llm.configured()) {
            try {
                String sys = "You translate text from " + LanguageUtil.displayName(f) + " to " + LanguageUtil.displayName(t)
                        + " for Indian farmers. Keep crop, pest and disease names accurate. Keep numbers, units, dates, "
                        + "place names and URLs unchanged. Use simple spoken language. Output only the translation.";
                return new Translated(llm.complete(sys, text, 1500), true, "claude");
            } catch (ExternalServiceException e) { log.warn("Claude translation failed: {}", e.getMessage()); }
        }
        return new Translated(text, false, "none");
    }
}
