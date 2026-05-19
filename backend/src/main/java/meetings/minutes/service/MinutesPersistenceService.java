package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.config.FileUploadConfig;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.AiSchedule;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.validator.MinutesValidator;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import meetings.template.service.TemplateService;
import meetings.template.service.model.TemplateDto;
import meetings.wallet.service.WalletCreditService;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles persistence operations for meeting minutes generation.
 * Separated to ensure proper transaction boundaries via Spring AOP proxy.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinutesPersistenceService {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"));

    private final FileUploadConfig fileUploadConfig;
    private final MinutesRepository minutesRepository;
    private final SessionRepository sessionRepository;
    private final TemplateService templateService;
    private final UserRepository userRepository;
    private final WalletCreditService walletCreditService;
    private final ObjectMapper objectMapper;
    private final FileStorageService fileStorageService;
    private final StoragePaths storagePaths;
    private final MinutesValidator minutesValidator;
    private final MinutesDocumentService minutesDocumentService;

    /**
     * Saves the generated minutes to the database.
     * This method runs in its own transaction to minimize connection holding time.
     */
    @Transactional
    public MinutesResultDto saveMinutes(
            Long userId,
            Long sessionId,
            LocalDateTime meetingDateTime,
            String transcript,
            Long templateId,
            MinutesGenerationResponse aiResponse) {

        Session session = sessionRepository.getReferenceById(sessionId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "User not found. userId=" + userId));
        TemplateDto templateDto = templateService.retrieve(userId, templateId);

        AiMinutesResponse parsed = aiResponse.getParsedResponse();
        String summary = parsed.getSummary() != null ? parsed.getSummary() : parsed.getRawContent();

        Minutes minutes = Minutes.create(session, user, transcript, templateDto.getName(),
                parsed.getTitle(), summary, parsed.getParticipants(), meetingDateTime);

        // Map and Add Schedules
        if (parsed.getSchedules() != null) {
            for (AiSchedule aiSchedule : parsed.getSchedules()) {
                LocalDateTime dueAt = parseDueAt(aiSchedule.getDueAt());

                MinutesSchedule schedule = MinutesSchedule.builder()
                        .name(aiSchedule.getName())
                        .dueAt(dueAt)
                        .speaker(aiSchedule.getSpeaker())
                        .assignee(aiSchedule.getAssignee())
                        .originText(aiSchedule.getOriginText())
                        .utteredAt(meetingDateTime)
                        .build();

                minutes.addSchedule(schedule);
            }
        }

        // Copy email recipients from template
        if (templateDto.getEmailRecipients() != null) {
            minutes.setEmailRecipientsJson(templateDto.getEmailRecipients());
        }

        // Department name from template
        if (templateDto.getDepartmentName() != null) {
            minutes.setDepartmentName(templateDto.getDepartmentName());
        }

        minutes.setCompanyHeaderCenterText(templateDto.getCompanyHeaderCenterText());
        minutes.setDocumentSeparatorStyle(templateDto.getDocumentSeparatorStyle());

        if (templateDto.getLogPosition() != null) {
            minutes.setLogPosition(templateDto.getLogPosition().name());
        }

        // Copy logo file from template to create independent file for this meeting
        if (templateDto.getLogoFileId() != null) {
            try {
                FileDto templateLogoFile = fileStorageService.getFile(templateDto.getLogoFileId());

                if (templateLogoFile.getSizeBytes() > fileUploadConfig.getMaxLogoFileSizeBytes()) {
                    log.warn("Template logo file too large ({} bytes), skipping copy for minutes creation. templateId={}",
                            templateLogoFile.getSizeBytes(), templateId);
                } else {
                    Resource fileContent = fileStorageService.getFileContent(templateDto.getLogoFileId());

                    byte[] content;
                    try (InputStream is = fileContent.getInputStream()) {
                        content = is.readAllBytes();
                    }

                    // Extract filename from file path and determine content type from extension
                    String filePath = templateLogoFile.getFilePath();
                    String originalFilename = filePath.substring(filePath.lastIndexOf('/') + 1);
                    String contentType = determineContentType(templateLogoFile.getExtension());

                    MockMultipartFile logoCopy = new MockMultipartFile(
                            originalFilename,
                            originalFilename,
                            contentType,
                            content
                    );

                    String basePath = storagePaths.getMinutesLogoPath(minutes.getId());
                    FileDto newLogoFile = fileStorageService.putFile(null, logoCopy, basePath);

                    minutes.setLogoFileId(newLogoFile.getId());

                }
            } catch (ResourceNotFoundException e) {
                log.warn("Template logo file not found (fileId={}), skipping copy for minutes creation. templateId={}",
                        templateDto.getLogoFileId(), templateId);
            } catch (IOException e) {
                log.error("Failed to copy template logo file (fileId={}) for minutes creation. templateId={}",
                        templateDto.getLogoFileId(), templateId, e);
            }
        }

        // Author from logged-in user (not AI inference)
        if (Boolean.TRUE.equals(templateDto.getUseAuthor())) {
            minutes.setAuthor(user.getName());
        }

        if (Boolean.TRUE.equals(templateDto.getUseMeetingContent()) && parsed.getMeetingContent() != null) {
            minutes.setMeetingContent(parsed.getMeetingContent());
        }

        if (Boolean.TRUE.equals(templateDto.getUseRemarks()) && parsed.getRemarks() != null) {
            minutes.setRemarks(parsed.getRemarks());
        }

        List<String> validatedSectionOrders = minutesValidator.validateSectionOrders(templateDto.getOrders());
        minutes.setSectionOrders(validatedSectionOrders != null
                ? validatedSectionOrders
                : new ArrayList<>());

        // Decisions from AI (합의된 사항)
        if (Boolean.TRUE.equals(templateDto.getUseDecisions()) && parsed.getDecisions() != null) {
            minutes.setDecisionsJson(parsed.getDecisions());
        }

        // Custom fields (e.g., 하이)
        if (parsed.getCustomFields() != null && !parsed.getCustomFields().isEmpty()) {
            minutes.setAdditionalFieldsJson(objectMapper.valueToTree(parsed.getCustomFields()));
        }

        minutes = minutesRepository.save(minutes);

        // Deduct wallet credit for the session's audio file
        walletCreditService.deductCreditForSession(sessionId, session.getCompany().getId());

        // Keep generated documents synchronized with latest minutes data.
        minutesDocumentService.putAllByMinutesId(user, minutes.getId());

        log.info("Minutes saved successfully. minutesId={}, sessionId={}", minutes.getId(), sessionId);

        return MinutesResultDto.of(minutes);
    }

    private LocalDateTime parseDueAt(String dueAtStr) {
        if (dueAtStr == null || dueAtStr.isBlank()) {
            return null;
        }
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(dueAtStr, formatter);
            } catch (DateTimeParseException e) {
                // Try next formatter
            }
        }
        log.warn("Could not parse dueAt: {}", dueAtStr);
        return null;
    }

    private String determineContentType(String extension) {
        if (extension == null) {
            return "application/octet-stream";
        }
        String ext = extension.toLowerCase();
        return switch (ext) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "svg" -> "image/svg+xml";
            case "webp" -> "image/webp";
            case "bmp" -> "image/bmp";
            default -> "application/octet-stream";
        };
    }
}
