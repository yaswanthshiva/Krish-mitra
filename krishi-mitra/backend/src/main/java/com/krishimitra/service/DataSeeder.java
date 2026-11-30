package com.krishimitra.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishimitra.entity.GovernmentScheme;
import com.krishimitra.entity.KnowledgeDocument;
import com.krishimitra.repository.GovernmentSchemeRepository;
import com.krishimitra.repository.KnowledgeDocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;

/**
 * Loads starter content on first run. The knowledge entries are short general-agronomy SEED summaries, labelled as such
 * in their source field. Replace/extend them with real ICAR / state agricultural university / KVK documents
 * (see README, "Adding trusted documents").
 */
@Component
@Slf4j
public class DataSeeder implements CommandLineRunner {
    record SeedDoc(String title, String sourceOrg, String crop, String category, String reference, String sourceUrl, String content) {}
    record SeedScheme(String name, String description, String eligibility, String documents, String applicationProcess, String officialUrl) {}

    private final KnowledgeDocumentRepository docs;
    private final GovernmentSchemeRepository schemes;
    private final ObjectMapper mapper;

    public DataSeeder(KnowledgeDocumentRepository docs, GovernmentSchemeRepository schemes, ObjectMapper mapper) {
        this.docs = docs; this.schemes = schemes; this.mapper = mapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (docs.count() == 0) {
            try (InputStream in = new ClassPathResource("seed/knowledge.json").getInputStream()) {
                for (SeedDoc s : mapper.readValue(in, new TypeReference<List<SeedDoc>>() {})) {
                    KnowledgeDocument d = new KnowledgeDocument();
                    d.setTitle(s.title()); d.setSourceOrg(s.sourceOrg()); d.setCrop(s.crop()); d.setCategory(s.category());
                    d.setDocReference(s.reference()); d.setSourceUrl(s.sourceUrl()); d.setContent(s.content());
                    docs.save(d);
                }
            }
            log.info("Seeded {} knowledge documents", docs.count());
        }
        if (schemes.count() == 0) {
            try (InputStream in = new ClassPathResource("seed/schemes.json").getInputStream()) {
                for (SeedScheme s : mapper.readValue(in, new TypeReference<List<SeedScheme>>() {})) {
                    GovernmentScheme g = new GovernmentScheme();
                    g.setName(s.name()); g.setDescription(s.description()); g.setEligibility(s.eligibility());
                    g.setDocuments(s.documents()); g.setApplicationProcess(s.applicationProcess()); g.setOfficialUrl(s.officialUrl());
                    schemes.save(g);
                }
            }
        }
    }
}
