package com.krishimitra.agent;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.dto.Dtos.SourceRef;
import com.krishimitra.integration.LlmClient;
import com.krishimitra.service.RetrievalService;
import com.krishimitra.service.RetrievalService.Hit;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Government Schemes Agent: answers only from official scheme documents in the knowledge base. */
@Component
public class SchemesAgent implements Agent {
    private static final String SYSTEM = """
            You are the Government Schemes Agent of AI Krishi Mitra. Use ONLY the EVIDENCE supplied.
            Explain what the scheme is, who may be eligible, the documents usually needed and how to apply, in simple steps.
            Do not promise eligibility or any amount; say the farmer must check current rules on the official website.
            Mention the official website if it appears in the evidence. Plain text, no markdown, under 170 words.
            """;
    private final RetrievalService retrieval;
    private final LlmClient llm;

    public SchemesAgent(RetrievalService retrieval, LlmClient llm) { this.retrieval = retrieval; this.llm = llm; }

    @Override public AgentName name() { return AgentName.SCHEMES_AGENT; }

    @Override
    public AgentResult execute(AgentContext ctx) {
        String q = (ctx.analysis().scheme() != null ? ctx.analysis().scheme() + " " : "") + ctx.query();
        List<Hit> hits = retrieval.search(q, null, Set.of("SCHEME"), 3);
        if (hits.isEmpty()) return AgentResult.noEvidence(name(), "No official scheme information matching this was found.");
        StringBuilder evidence = new StringBuilder();
        Map<String, SourceRef> sources = new LinkedHashMap<>();
        for (Hit h : hits) {
            evidence.append(h.chunk().title()).append(" (").append(h.chunk().org()).append("): ").append(h.chunk().text()).append("\n\n");
            sources.putIfAbsent(h.chunk().title(), new SourceRef(h.chunk().title(), h.chunk().org(), h.chunk().reference(), h.chunk().url()));
        }
        String summary;
        try {
            if (!llm.configured()) throw new ExternalServiceException("Claude", "not configured");
            summary = llm.complete(SYSTEM, "Farmer's question: " + ctx.query() + "\n\nEVIDENCE:\n" + evidence, 600);
        } catch (ExternalServiceException e) {
            summary = "Official scheme information (AI summary unavailable): " + hits.get(0).chunk().text();
        }
        return AgentResult.ok(name(), summary, List.copyOf(sources.values()), null, false, false, evidence.toString());
    }
}
