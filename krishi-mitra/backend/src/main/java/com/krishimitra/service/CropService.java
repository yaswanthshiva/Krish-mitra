package com.krishimitra.service;

import com.krishimitra.agent.AgentName;
import com.krishimitra.agent.AgentResult;
import com.krishimitra.agent.Analysis;
import com.krishimitra.agent.ResponseValidator;
import com.krishimitra.common.BadRequestException;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.dto.Dtos.CropAnalysisResponse;
import com.krishimitra.dto.Dtos.CropAnalyzeRequest;
import com.krishimitra.integration.LlmClient;
import com.krishimitra.service.TranslationService.Translated;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Crop health analysis from symptoms, free text and (optionally) a photo. Never claims a confirmed diagnosis. */
@Service
public class CropService {
    public static final String DISCLAIMER = "This is guidance on possible causes, not a confirmed diagnosis. "
            + "Please confirm with your local agriculture officer or Krishi Vigyan Kendra before using any treatment.";
    private static final long MAX_IMAGE = 5L * 1024 * 1024;
    private static final String VISION_SYSTEM = """
            You are helping a crop-health assistant. Describe ONLY what is visibly observable in the farmer's photo:
            plant part, colour changes, spots (shape and colour), holes, curling, insects, pattern across the leaf, how severe it looks.
            Do NOT name a disease, pest or cause. If the image does not clearly show a plant or crop, reply exactly: INVALID_IMAGE.
            Plain English, under 60 words.
            """;

    private final AgentFacade facade;
    private final TranslationService translation;
    private final ResponseValidator validator;
    private final LlmClient llm;

    public CropService(AgentFacade facade, TranslationService translation, ResponseValidator validator, LlmClient llm) {
        this.facade = facade; this.translation = translation; this.validator = validator; this.llm = llm;
    }

    public CropAnalysisResponse analyze(Long farmerId, CropAnalyzeRequest req, String visualObservations) {
        String lang = LanguageUtil.normalize(req.language());
        List<String> symptoms = new ArrayList<>();
        if (req.symptoms() != null) symptoms.addAll(req.symptoms());
        String desc = req.description() == null ? "" : req.description().trim();
        boolean translated = true;
        if (!desc.isEmpty() && !lang.equals("en")) {
            Translated t = translation.translate(desc, lang, "en");
            translated = t.ok();
            desc = t.text();
        }
        if (!desc.isEmpty()) symptoms.add(desc);
        if (visualObservations != null) symptoms.add(visualObservations);
        if (symptoms.isEmpty()) throw new BadRequestException("Please select a symptom, describe the problem, or upload a photo.");

        String context = req.growthStage() == null || req.growthStage().isBlank() ? null : "growth stage: " + req.growthStage();
        Analysis a = new Analysis("CROP_DISEASE", req.crop(), symptoms, context, null, null, null, List.of("CROP_AGENT"), false, List.of());
        String query = "Crop " + req.crop() + ". Symptoms: " + String.join("; ", symptoms);
        AgentResult r = facade.run(farmerId, AgentName.CROP_AGENT, a, query);

        String english = validator.validate(r.summary(), List.of(r)).text();
        Translated out = translation.translate(english, "en", lang);
        Translated dis = translation.translate(DISCLAIMER, "en", lang);
        return new CropAnalysisResponse(r.status().name(), out.ok() ? out.text() : english, english, r.sources(),
                dis.ok() ? dis.text() : DISCLAIMER, visualObservations, out.ok() && translated);
    }

    public CropAnalysisResponse analyzeImage(Long farmerId, MultipartFile image, String crop, String stage, String description, String language) {
        if (image == null || image.isEmpty()) throw new BadRequestException("Please choose a photo.");
        if (image.getSize() > MAX_IMAGE) throw new BadRequestException("The photo is too large. Please upload one under 5 MB.");
        byte[] bytes;
        try { bytes = image.getBytes(); } catch (IOException e) { throw new BadRequestException("The photo could not be read."); }
        String mediaType = sniff(bytes);                       // trust file content, not the client-sent header
        if (mediaType == null) throw new BadRequestException("Only JPEG, PNG or WebP photos are accepted.");
        if (!llm.configured()) throw new ExternalServiceException("Claude", "Photo analysis is not available right now. Please describe the problem in text.");

        String obs = llm.completeWithImage(VISION_SYSTEM, "Crop reported by farmer: " + crop + ". Describe what you see.", bytes, mediaType, 250);
        if (obs.trim().startsWith("INVALID_IMAGE"))
            throw new BadRequestException("The photo does not clearly show a crop plant. Please upload a clear, close photo of the affected leaf or plant.");
        return analyze(farmerId, new CropAnalyzeRequest(crop, stage, List.of(), description, language), obs.trim());
    }

    static String sniff(byte[] b) {
        if (b.length > 12 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        return null;
    }
}
