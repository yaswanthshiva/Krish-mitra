package com.krishimitra.agent;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.dto.Dtos.SourceRef;
import com.krishimitra.integration.LlmClient;
import com.krishimitra.service.Glossary;
import com.krishimitra.service.RetrievalService;
import com.krishimitra.service.RetrievalService.Hit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Crop Intelligence Agent: RAG over the agricultural knowledge base, then an evidence-bound explanation. */
@Component
@Slf4j
public class CropAgent implements Agent {
    static final Set<String> CATEGORIES = Set.of("DISEASE_PEST", "NUTRIENT", "MANAGEMENT", "IRRIGATION", "WEATHER");
    private static final String SYSTEM = """
            You are the Crop Intelligence Agent of AI Krishi Mitra, helping farmers in India.
            Use ONLY the EVIDENCE supplied. Rules:
            1. Give possible causes, never a confirmed diagnosis.
            2. Explain how the farmer can tell the causes apart by looking at the plant, field or insects.
            3. Suggest safe next steps (observation, drainage, soil testing, contacting the KVK or agriculture officer).
            4. Do NOT name pesticides or fertilisers, and do NOT give doses or quantities, unless they appear in EVIDENCE.
            5. If the evidence does not cover the question, say so plainly.
            6. End with at most two short follow-up questions that would narrow down the cause.
            Plain text only, no markdown, no more than 180 words.
            """;

    private final RetrievalService retrieval;
    private final LlmClient llm;

    public CropAgent(RetrievalService retrieval, LlmClient llm) { this.retrieval = retrieval; this.llm = llm; }

    @Override public AgentName name() { return AgentName.CROP_AGENT; }

    @Override
    public AgentResult execute(AgentContext ctx) {
        Analysis a = ctx.analysis();
        String crop = Glossary.canonicalCrop(a.crop());
        String q = (String.join(" ", a.symptoms()) + " " + (a.context() == null ? "" : a.context())).trim();
        if (q.isBlank()) q = ctx.query();
        List<Hit> hits = retrieval.search(q, crop, CATEGORIES, 5);
        if (hits.isEmpty())
            return AgentResult.noEvidence(name(), "No reliable guidance on this was found in the knowledge base.");

        StringBuilder evidence = new StringBuilder();
        Map<String, SourceRef> sources = new LinkedHashMap<>();
        int i = 1;
        for (Hit h : hits) {
            evidence.append('[').append(i++).append("] ").append(h.chunk().title()).append(" (").append(h.chunk().org()).append("): ")
                    .append(h.chunk().text()).append("\n\n");
            sources.putIfAbsent(h.chunk().title(), new SourceRef(h.chunk().title(), h.chunk().org(), h.chunk().reference(), h.chunk().url()));
        }
        String summary;
        if (llm.configured()) {
            try {
                String user = "Farmer's question: " + ctx.query() + "\nCrop: " + (crop == null ? "unknown" : Glossary.display(crop))
                        + "\nObserved: " + q + "\n\nEVIDENCE:\n" + evidence;
                summary = llm.complete(SYSTEM, user, 700);
            } catch (ExternalServiceException e) {
                summary = fallback(hits);
            }
        } else summary = fallback(hits);
        return AgentResult.ok(name(), summary, List.copyOf(sources.values()), null, false, false, evidence.toString());
    }

    private static String fallback(List<Hit> hits) {
        StringBuilder sb = new StringBuilder("Guidance found in the knowledge base (AI summary unavailable): ");
        hits.stream().limit(2).forEach(h -> sb.append(h.chunk().text()).append(' '));
        return sb.toString().trim();
    }
}
