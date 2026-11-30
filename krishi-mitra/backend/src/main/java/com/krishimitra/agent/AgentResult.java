package com.krishimitra.agent;

import com.krishimitra.dto.Dtos.SourceRef;

import java.util.List;

/**
 * What a specialist agent hands back. {@code evidence} is the raw retrieved text, which the validator uses to
 * check that dosages in the final answer are actually supported by a source.
 */
public record AgentResult(AgentName agent, Status status, String summary, List<SourceRef> sources, String dataTimestamp,
                          boolean simulated, boolean stale, String evidence) {
    public enum Status { OK, NEEDS_INFO, NO_EVIDENCE, UNAVAILABLE }

    public static AgentResult ok(AgentName a, String summary, List<SourceRef> sources, String ts, boolean simulated, boolean stale, String evidence) {
        return new AgentResult(a, Status.OK, summary, sources, ts, simulated, stale, evidence == null ? "" : evidence);
    }
    public static AgentResult needsInfo(AgentName a, String message) { return new AgentResult(a, Status.NEEDS_INFO, message, List.of(), null, false, false, ""); }
    public static AgentResult noEvidence(AgentName a, String message) { return new AgentResult(a, Status.NO_EVIDENCE, message, List.of(), null, false, false, ""); }
    public static AgentResult unavailable(AgentName a, String message) { return new AgentResult(a, Status.UNAVAILABLE, message, List.of(), null, false, false, ""); }
}
