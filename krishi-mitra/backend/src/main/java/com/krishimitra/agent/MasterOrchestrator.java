package com.krishimitra.agent;

import com.krishimitra.agent.AgentResult.Status;
import com.krishimitra.dto.Dtos.AgentStatus;
import com.krishimitra.dto.Dtos.SourceRef;
import com.krishimitra.integration.LlmClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Master Orchestrator: analyse -> pick agents -> run them in parallel (with timeouts) -> compose one answer ->
 * validate. All of this happens in English; translation is handled by the caller (ChatService).
 */
@Component
@Slf4j
public class MasterOrchestrator {
    public record Result(Analysis analysis, List<AgentResult> results, String answerEnglish, List<String> warnings,
                         List<AgentStatus> statuses, List<SourceRef> sources, boolean simulated) {}

    private static final String COMPOSE_SYSTEM = """
            You are AI Krishi Mitra, a voice assistant for farmers in India. Write ONE spoken-style answer in simple English
            using ONLY the AGENT RESULTS provided. Rules:
            - No markdown, no bullet symbols, no headings; short sentences that sound natural when read aloud; at most 150 words.
            - Combine the agents' information into one clear recommendation (for example, how the weather affects the crop problem).
            - Treat crop problems as possible causes, never as confirmed diagnoses.
            - If an agent says NEEDS_INFO, ask the farmer for that information. If the analysis says clarification is needed, ask at most two of the clarifying questions at the end.
            - If an agent is UNAVAILABLE or has NO_EVIDENCE, say so honestly. Never invent weather, prices, scheme rules or dosages.
            - Keep any dates, sources, numbers and units exactly as given.
            """;

    private final Map<AgentName, Agent> agents = new EnumMap<>(AgentName.class);
    private final IntentAnalyzer analyzer;
    private final ResponseValidator validator;
    private final LlmClient llm;
    private final ExecutorService executor;
    private final long timeoutSeconds;

    public MasterOrchestrator(List<Agent> agentList, IntentAnalyzer analyzer, ResponseValidator validator, LlmClient llm,
                              ExecutorService agentExecutor, @Value("${krishi.agents.timeout-seconds:25}") long timeoutSeconds) {
        agentList.forEach(a -> agents.put(a.name(), a));
        this.analyzer = analyzer; this.validator = validator; this.llm = llm; this.executor = agentExecutor; this.timeoutSeconds = timeoutSeconds;
    }

    public static List<AgentName> agentsForIntent(String intent) {
        return switch (intent) {
            case "WEATHER_INFORMATION" -> List.of(AgentName.WEATHER_AGENT);
            case "IRRIGATION_ADVICE" -> List.of(AgentName.CROP_AGENT, AgentName.WEATHER_AGENT);
            case "MARKET_PRICE" -> List.of(AgentName.MARKET_AGENT);
            case "GOVERNMENT_SCHEME" -> List.of(AgentName.SCHEMES_AGENT);
            default -> List.of(AgentName.CROP_AGENT);
        };
    }

    public Result handle(String english, List<String> history, AgentContext.Profile profile) {
        Analysis analysis = analyzer.analyze(english, history, profile.registeredCrops());
        Set<AgentName> selected = new LinkedHashSet<>(agentsForIntent(analysis.intent()));
        for (String n : analysis.agentsRequired()) {
            try { selected.add(AgentName.valueOf(n)); } catch (IllegalArgumentException ignored) { /* unknown name from LLM */ }
        }
        AgentContext ctx = AgentContext.from(profile, english, analysis, history);
        log.info("Orchestrator: intent={} agents={}", analysis.intent(), selected);

        List<CompletableFuture<AgentResult>> futures = selected.stream().map(name ->
                CompletableFuture.supplyAsync(() -> agents.get(name).execute(ctx), executor)
                        .orTimeout(timeoutSeconds, TimeUnit.SECONDS)
                        .exceptionally(ex -> {
                            log.warn("Agent {} failed: {}", name, ex.toString());
                            return AgentResult.unavailable(name, "This part could not be completed in time.");
                        })).toList();
        List<AgentResult> results = futures.stream().map(CompletableFuture::join).toList();

        String composed = compose(english, analysis, results, history);
        ResponseValidator.Outcome v = validator.validate(composed, results);

        List<AgentStatus> statuses = results.stream().map(r -> new AgentStatus(r.agent().name(), r.status().name(),
                r.status() == Status.OK ? null : r.summary())).toList();
        Map<String, SourceRef> src = new LinkedHashMap<>();
        results.stream().filter(r -> r.status() == Status.OK).flatMap(r -> r.sources().stream()).forEach(s -> src.putIfAbsent(s.title(), s));
        boolean sim = results.stream().anyMatch(AgentResult::simulated);
        return new Result(analysis, results, v.text(), v.warnings(), statuses, List.copyOf(src.values()), sim);
    }

    private String compose(String english, Analysis a, List<AgentResult> results, List<String> history) {
        boolean anyOk = results.stream().anyMatch(r -> r.status() == Status.OK || r.status() == Status.NEEDS_INFO);
        if (!anyOk) return results.stream().map(AgentResult::summary).distinct().collect(Collectors.joining(" "));
        if (llm.configured()) {
            try {
                StringBuilder u = new StringBuilder();
                if (!history.isEmpty()) u.append("Recent conversation:\n").append(String.join("\n", history)).append("\n\n");
                u.append("Farmer's message: ").append(english).append("\n");
                u.append("Analysis: intent=").append(a.intent()).append(", crop=").append(a.crop()).append(", symptoms=").append(a.symptoms())
                        .append(", needsClarification=").append(a.needsClarification()).append(", clarifyingQuestions=").append(a.clarifyingQuestions()).append("\n\nAGENT RESULTS:\n");
                for (AgentResult r : results)
                    u.append("- ").append(r.agent()).append(" [").append(r.status()).append("]").append(r.dataTimestamp() != null ? " (data time: " + r.dataTimestamp() + ")" : "")
                            .append(": ").append(r.summary()).append("\n");
                return llm.complete(COMPOSE_SYSTEM, u.toString(), 600);
            } catch (Exception e) {
                log.warn("Composition failed, using plain agent summaries: {}", e.getMessage());
            }
        }
        // Deterministic fallback: no LLM available, so join agent outputs as they are.
        return results.stream().map(AgentResult::summary).collect(Collectors.joining(" "));
    }
}
