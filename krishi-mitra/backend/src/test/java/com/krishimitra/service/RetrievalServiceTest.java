package com.krishimitra.service;

import com.krishimitra.entity.KnowledgeDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RetrievalServiceTest {
    private RetrievalService svc;

    private static KnowledgeDocument doc(String title, String crop, String cat, String text) {
        KnowledgeDocument d = new KnowledgeDocument();
        d.setTitle(title); d.setSourceOrg("Test"); d.setCrop(crop); d.setCategory(cat); d.setContent(text);
        return d;
    }

    @BeforeEach
    void setUp() {
        svc = new RetrievalService(null);
        svc.buildIndex(List.of(
                doc("Cotton yellowing", "COTTON", "DISEASE_PEST", "Yellow leaves in cotton may be nitrogen shortage or whitefly damage."),
                doc("Paddy blast", "PADDY", "DISEASE_PEST", "Blast shows spindle shaped spots with grey centres on paddy leaves."),
                doc("PM-KISAN", "GENERAL", "SCHEME", "Income support of rupees six thousand per year to farmer families.")));
    }

    @Test
    void findsCropSpecificEvidence() {
        var hits = svc.search("yellowing leaves", "COTTON", Set.of("DISEASE_PEST"), 3);
        assertFalse(hits.isEmpty());
        assertEquals("Cotton yellowing", hits.get(0).chunk().title());
    }

    @Test
    void doesNotReturnOtherCropsDocuments() {
        var hits = svc.search("spindle spots leaves", "COTTON", Set.of("DISEASE_PEST"), 3);
        assertTrue(hits.stream().noneMatch(h -> h.chunk().crop().equals("PADDY")));
    }

    @Test
    void emptyWhenNothingMatches() {
        assertTrue(svc.search("submarine engine", "COTTON", null, 3).isEmpty());
    }

    @Test
    void categoryFilterWorks() {
        assertFalse(svc.search("income support farmer", null, Set.of("SCHEME"), 3).isEmpty());
        assertTrue(svc.search("income support farmer", null, Set.of("DISEASE_PEST"), 3).isEmpty());
    }

    @Test
    void stemmingMatchesYellowVariants() {
        assertEquals(RetrievalService.tokenize("yellow").get(0), RetrievalService.tokenize("yellowing").get(0));
        assertEquals("leaf", RetrievalService.tokenize("leaves").get(0));
    }
}
