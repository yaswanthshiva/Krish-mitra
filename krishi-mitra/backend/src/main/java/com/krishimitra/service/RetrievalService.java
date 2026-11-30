package com.krishimitra.service;

import com.krishimitra.entity.KnowledgeDocument;
import com.krishimitra.repository.KnowledgeDocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * RAG retrieval: documents are cleaned, chunked and indexed in memory; queries are ranked with BM25.
 * Keyword ranking keeps the hackathon stack to a single database. To move to vector search, replace
 * {@link #search} with a pgvector similarity query; the agents only depend on this method.
 */
@Service
@Slf4j
public class RetrievalService {
    public record Chunk(Long docId, String title, String org, String reference, String url, String crop,
                        String category, String text, Map<String, Integer> tf, int len) {}
    public record Hit(Chunk chunk, double score) {}

    private static final double K1 = 1.4, B = 0.75, MIN_SCORE = 0.3;
    private static final int MAX_CHUNK = 650;
    private static final Set<String> STOP = Set.of("the", "and", "for", "are", "with", "that", "this", "from", "what", "how",
            "can", "has", "have", "not", "but", "its", "may", "any", "all", "you", "your", "was", "were", "been", "into", "than",
            "then", "when", "which", "will", "should", "would", "could", "also", "there", "their", "them", "they", "does", "did",
            "about", "after", "before", "over", "some", "such", "more", "most", "very", "just", "like", "our", "out", "off", "use",
            "used", "using", "is", "in", "on", "of", "to", "a", "an", "it", "or", "as", "at", "be", "by", "my", "me", "i", "do");

    private final KnowledgeDocumentRepository repo;
    private volatile List<Chunk> chunks = List.of();
    private volatile Map<String, Integer> df = Map.of();
    private volatile double avgLen = 1;

    public RetrievalService(KnowledgeDocumentRepository repo) { this.repo = repo; }

    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        buildIndex(repo.findAll());
        log.info("Knowledge index built: {} chunks", chunks.size());
    }

    public synchronized void buildIndex(List<KnowledgeDocument> docs) {
        List<Chunk> out = new ArrayList<>();
        Map<String, Integer> d = new HashMap<>();
        for (KnowledgeDocument doc : docs) {
            for (String piece : split(doc.getContent())) {
                List<String> toks = tokenize(doc.getTitle() + " " + piece);
                Map<String, Integer> tf = new HashMap<>();
                toks.forEach(t -> tf.merge(t, 1, Integer::sum));
                tf.keySet().forEach(t -> d.merge(t, 1, Integer::sum));
                out.add(new Chunk(doc.getId(), doc.getTitle(), doc.getSourceOrg(), doc.getDocReference(), doc.getSourceUrl(),
                        doc.getCrop() == null ? "GENERAL" : doc.getCrop().toUpperCase(Locale.ROOT), doc.getCategory(),
                        piece, tf, Math.max(1, toks.size())));
            }
        }
        double avg = out.isEmpty() ? 1 : out.stream().mapToInt(Chunk::len).average().orElse(1);
        this.chunks = out; this.df = d; this.avgLen = avg;
    }

    /**
     * @param crop       canonical crop code or null; GENERAL documents always qualify
     * @param categories allowed categories, or null for all
     */
    public List<Hit> search(String query, String crop, Set<String> categories, int k) {
        List<String> qs = tokenize(query);
        if (qs.isEmpty()) return List.of();
        Set<String> terms = new LinkedHashSet<>(qs);
        List<Chunk> cs = chunks; int n = cs.size();
        List<Hit> hits = new ArrayList<>();
        for (Chunk c : cs) {
            if (crop != null && !c.crop().equals(crop) && !c.crop().equals("GENERAL")) continue;
            if (categories != null && !categories.contains(c.category())) continue;
            double score = 0;
            for (String t : terms) {
                int f = c.tf().getOrDefault(t, 0);
                if (f == 0) continue;
                int dfi = df.getOrDefault(t, 0);
                double idf = Math.log(1 + (n - dfi + 0.5) / (dfi + 0.5));
                score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * c.len() / avgLen));
            }
            if (crop != null && c.crop().equals(crop)) score *= 1.15;   // prefer crop-specific over general
            if (score >= MIN_SCORE) hits.add(new Hit(c, score));
        }
        hits.sort(Comparator.comparingDouble(Hit::score).reversed());
        return hits.size() > k ? hits.subList(0, k) : hits;
    }

    static List<String> split(String content) {
        List<String> out = new ArrayList<>();
        if (content == null) return out;
        StringBuilder cur = new StringBuilder();
        for (String p : content.replace("\r", "").split("\\n\\s*\\n")) {
            String para = p.replaceAll("\\s+", " ").trim();
            if (para.isEmpty()) continue;
            if (cur.length() > 0 && cur.length() + para.length() > MAX_CHUNK) { out.add(cur.toString().trim()); cur.setLength(0); }
            cur.append(para).append(' ');
        }
        if (cur.length() > 0) out.add(cur.toString().trim());
        return out;
    }

    public static List<String> tokenize(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String t : s.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (t.length() < 2 || STOP.contains(t)) continue;
            if (t.equals("leaves")) t = "leaf";
            out.add(t.length() > 6 ? t.substring(0, 6) : t);   // crude stemming: yellow/yellowing/yellowish -> yellow
        }
        return out;
    }
}
