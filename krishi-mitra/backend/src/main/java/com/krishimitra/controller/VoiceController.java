package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.common.BadRequestException;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.integration.SarvamClient;
import com.krishimitra.integration.SarvamClient.SttResult;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Voice pipeline endpoints (chained architecture): transcribe -> chat -> synthesize.
 * Audio is processed in memory and never written to disk or the database.
 */
@RestController
@RequestMapping("/api/voice")
public class VoiceController {
    private final SarvamClient sarvam;
    private final ChatService chat;

    public VoiceController(SarvamClient sarvam, ChatService chat) { this.sarvam = sarvam; this.chat = chat; }

    @PostMapping(value = "/transcribe", consumes = "multipart/form-data")
    public ApiResponse<TranscribeResponse> transcribe(@RequestParam("audio") MultipartFile audio,
                                                      @RequestParam(value = "language", required = false) String language) throws IOException {
        if (audio.isEmpty()) throw new BadRequestException("No audio was received.");
        String ct = audio.getContentType() == null ? "" : audio.getContentType();
        if (!(ct.startsWith("audio/") || ct.equals("application/octet-stream") || ct.equals("video/webm")))
            throw new BadRequestException("Unsupported audio type.");
        String hint = language == null || language.isBlank() || language.equals("auto") ? null : LanguageUtil.normalize(language);
        String name = audio.getOriginalFilename() == null || audio.getOriginalFilename().isBlank() ? "speech.wav" : audio.getOriginalFilename();
        SttResult r = sarvam.speechToText(audio.getBytes(), name, hint);
        if (r.transcript().isBlank()) throw new BadRequestException("I could not hear anything. Please speak closer to the phone and try again.");
        return ApiResponse.ok(new TranscribeResponse(r.transcript(), r.language() == null ? hint : r.language()));
    }

    @PostMapping("/chat")
    public ApiResponse<ChatResponse> chat(Authentication a, @Valid @RequestBody ChatRequest r) {
        return ApiResponse.ok(chat.chat(AuthUtil.farmerId(a), r));
    }

    @PostMapping("/synthesize")
    public ApiResponse<SynthesizeResponse> synthesize(@Valid @RequestBody SynthesizeRequest r) {
        String lang = LanguageUtil.normalize(r.language());
        return ApiResponse.ok(new SynthesizeResponse(sarvam.textToSpeech(r.text(), lang), "audio/wav", lang));
    }
}
