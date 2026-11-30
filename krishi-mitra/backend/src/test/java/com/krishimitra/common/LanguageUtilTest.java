package com.krishimitra.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LanguageUtilTest {
    @Test void normalizesTags() {
        assertEquals("te", LanguageUtil.normalize("te-IN"));
        assertEquals("hi", LanguageUtil.normalize("Hindi"));
        assertEquals("en", LanguageUtil.normalize(null));
        assertEquals("te-IN", LanguageUtil.sarvamCode("te"));
    }
    @Test void chunksOnSentenceBoundariesWithinLimit() {
        var parts = LanguageUtil.chunk("One two three. Four five six. Seven eight nine.", 20);
        assertTrue(parts.size() >= 2);
        assertTrue(parts.stream().allMatch(p -> p.length() <= 20));
        assertEquals("One two three. Four five six. Seven eight nine.".replace(" ", ""), String.join("", parts).replace(" ", ""));
    }
    @Test void hardSplitsVeryLongSentence() {
        var parts = LanguageUtil.chunk("x".repeat(95), 40);
        assertEquals(3, parts.size());
    }
}
