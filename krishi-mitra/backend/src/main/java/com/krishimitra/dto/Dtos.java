package com.krishimitra.dto;

import com.krishimitra.service.WeatherService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** All request/response shapes. JPA entities are never returned from controllers. */
public final class Dtos {
    private Dtos() {}

    // ---- auth / farmer
    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
                                  @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "must be a 10-digit Indian mobile number") String mobile,
                                  @NotBlank @Size(min = 8, max = 100) String password,
                                  String preferredLanguage, String village, String district, String state) {}
    public record LoginRequest(@NotBlank String mobile, @NotBlank String password) {}
    public record FarmerDto(Long id, String name, String mobile, String village, String district, String state,
                            String preferredLanguage, boolean consentToStoreRecordings) {}
    public record AuthResponse(String token, FarmerDto farmer) {}
    public record ProfileUpdate(@Size(max = 100) String name, String village, String district, String state,
                                String preferredLanguage, Boolean consentToStoreRecordings) {}
    public record CropRequest(@NotBlank String name, String variety, String growthStage, LocalDate sowingDate) {}
    public record CropDto(Long id, String name, String variety, String growthStage, LocalDate sowingDate) {}
    public record FarmRequest(@NotBlank String name, Double landAreaAcres, String irrigationMethod, String village,
                              String district, Double latitude, Double longitude) {}
    public record FarmDto(Long id, String name, Double landAreaAcres, String irrigationMethod, String village,
                          String district, Double latitude, Double longitude, List<CropDto> crops) {}

    // ---- agents / voice
    public record SourceRef(String title, String organization, String reference, String url) {}
    public record AgentStatus(String agent, String status, String note) {}
    public record ChatRequest(@NotBlank @Size(max = 2000) String text, String language, Long conversationId) {}
    public record ChatResponse(Long conversationId, String language, String userTextEnglish, String answer,
                               String answerEnglish, String intent, List<AgentStatus> agents, List<SourceRef> sources,
                               boolean simulatedData, boolean translationOk, List<String> warnings) {}
    public record TranscribeResponse(String transcript, String language) {}
    public record SynthesizeRequest(@NotBlank @Size(max = 4000) String text, String language) {}
    public record SynthesizeResponse(List<String> audios, String mimeType, String language) {}
    public record AgentResponse(String agent, String status, String summary, String summaryEnglish,
                                List<SourceRef> sources, String dataTimestamp, boolean simulated, boolean translationOk) {}

    public record CropAnalyzeRequest(@NotBlank String crop, String growthStage, List<String> symptoms,
                                     String description, String language) {}
    public record CropAnalysisResponse(String status, String summary, String summaryEnglish, List<SourceRef> sources,
                                       String disclaimer, String visualObservations, boolean translationOk) {}
    public record WeatherQuery(String district, String crop, String language) {}
    public record WeatherAdvisoryResponse(WeatherService.WeatherReport report, String advisory, String advisoryEnglish,
                                          List<SourceRef> sources, boolean translationOk) {}
    public record MarketQuery(@NotBlank String commodity, String state, String district, String language) {}
    public record SchemeQuery(@NotBlank String query, String language) {}

    // ---- misc
    public record ComplaintRequest(@NotBlank @Size(max = 200) String subject, @NotBlank @Size(max = 4000) String description) {}
    public record ComplaintDto(Long id, String subject, String description, String status, Instant createdAt) {}
    public record ConversationSummary(Long id, String title, String language, Instant updatedAt) {}
    public record MessageDto(Long id, String role, String content, String englishContent, String intent,
                             boolean simulatedData, Instant createdAt) {}
    public record ConversationDetail(Long id, String title, String language, List<MessageDto> messages) {}
    public record SchemeDto(Long id, String name, String description, String eligibility, String documents,
                            String procedure, String officialUrl) {}
    public record AdvisoryDto(Long id, String title, String body, String source, String crop, Instant createdAt) {}
}
