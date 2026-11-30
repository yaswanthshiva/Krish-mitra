package com.krishimitra.service;

import com.krishimitra.common.BadRequestException;
import com.krishimitra.entity.KnowledgeDocument;
import com.krishimitra.repository.KnowledgeDocumentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Set;

/** Adds a trusted source document (already extracted to text) to the knowledge base and re-indexes. */
@Service
public class IngestionService {
    private static final Set<String> CATEGORIES = Set.of("DISEASE_PEST", "NUTRIENT", "MANAGEMENT", "IRRIGATION", "WEATHER", "SCHEME");
    private final KnowledgeDocumentRepository repo;
    private final RetrievalService retrieval;

    public IngestionService(KnowledgeDocumentRepository repo, RetrievalService retrieval) { this.repo = repo; this.retrieval = retrieval; }

    public Long ingest(String title, String org, String crop, String category, String reference, String url, LocalDate date, String text) {
        if (title == null || title.isBlank() || org == null || org.isBlank() || text == null || text.length() < 40)
            throw new BadRequestException("Title, source organisation and at least 40 characters of text are required.");
        String cat = category == null ? "" : category.toUpperCase();
        if (!CATEGORIES.contains(cat)) throw new BadRequestException("Category must be one of " + CATEGORIES);
        String c = crop == null || crop.isBlank() ? "GENERAL" : crop.toUpperCase();
        KnowledgeDocument d = new KnowledgeDocument();
        d.setTitle(title.trim()); d.setSourceOrg(org.trim()); d.setCrop(c); d.setCategory(cat);
        d.setDocReference(reference); d.setSourceUrl(url); d.setPublicationDate(date);
        d.setContent(text.replace("\u0000", "").trim());
        Long id = repo.save(d).getId();
        retrieval.rebuild();
        return id;
    }
}
