package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.accounts.service.EmailService;
import meetings.accounts.service.model.EmailAttachmentDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.common.exception.ServerException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.validator.MinutesDocumentAccessValidator;
import meetings.storage.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 회의록 문서 이메일 발송 유스케이스 구현체.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinutesDocumentEmailServiceImpl implements MinutesDocumentEmailService {

    private static final String DEFAULT_TITLE = "회의록";
    private static final String INVALID_FILENAME_CHARS_REGEX = "[\\\\/:*?\"<>|]";
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyMMddHHmm");
    private static final ZoneId SEOUL_ZONE_ID = ZoneId.of("Asia/Seoul");

    private final MinutesRepository minutesRepository;
    private final MinutesDocumentService minutesDocumentService;
    private final MinutesDocumentAccessValidator minutesDocumentAccessValidator;
    private final FileStorageService fileStorageService;
    private final EmailService emailService;

    @Override
    @Transactional
    public MinutesDocumentEmailSendResultDto sendByMinutesId(User user, Long minutesId, List<String> recipients) {
        if (minutesId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "minutesId is required");
        }

        List<String> normalizedRecipients = normalizeRecipients(recipients);
        if (normalizedRecipients.isEmpty()) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "recipients must not be empty");
        }

        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));
        minutesDocumentAccessValidator.validateCompanyAccess(user, minutes);

        List<MinutesDocumentResultDto> documents = minutesDocumentService.putAllByMinutesId(user, minutesId);
        Map<MinutesDocumentFormat, MinutesDocumentResultDto> documentsByFormat = new EnumMap<>(MinutesDocumentFormat.class);
        for (MinutesDocumentResultDto document : documents) {
            if (document == null || document.getFormat() == null) {
                continue;
            }
            documentsByFormat.put(document.getFormat(), document);
        }

        List<MinutesDocumentFormat> requiredFormats = MinutesDocumentFormat.documentBundleFormats();
        for (MinutesDocumentFormat requiredFormat : requiredFormats) {
            if (!documentsByFormat.containsKey(requiredFormat)) {
                throw new ServerException(
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "Failed to generate required documents for email. minutesId=" + minutesId
                );
            }
        }

        String sourceTitle = minutes.getTitle() == null ? DEFAULT_TITLE : minutes.getTitle();
        String firstTen = sourceTitle.length() > 10 ? sourceTitle.substring(0, 10) : sourceTitle;
        String fallbackSafeTitle = DEFAULT_TITLE.replaceAll(INVALID_FILENAME_CHARS_REGEX, "_");
        String candidateTitle = firstTen.isEmpty() ? fallbackSafeTitle : firstTen;
        String titlePrefix = candidateTitle.replaceAll(INVALID_FILENAME_CHARS_REGEX, "_");

        LocalDateTime timestampSource = minutes.getMeetingAt();
        if (timestampSource == null) {
            timestampSource = minutes.getCreatedAt();
        }
        if (timestampSource == null) {
            timestampSource = LocalDateTime.now(SEOUL_ZONE_ID);
        }
        String timestamp = FILE_TIMESTAMP_FORMATTER.format(timestampSource);

        List<EmailAttachmentDto> attachments = requiredFormats.stream()
                .map(format -> buildAttachment(
                        documentsByFormat.get(format),
                        "%s_%s.%s".formatted(titlePrefix, timestamp, format.getExtension())
                ))
                .toList();

        List<String> sentRecipients = new ArrayList<>();
        List<String> failedRecipients = new ArrayList<>();

        for (String recipient : normalizedRecipients) {
            boolean sent = emailService.sendMinutesDocumentsEmailSync(recipient, minutes.getTitle(), attachments);
            if (sent) {
                sentRecipients.add(recipient);
            } else {
                failedRecipients.add(recipient);
            }
        }

        return MinutesDocumentEmailSendResultDto.builder()
                .requestedRecipients(normalizedRecipients)
                .sentRecipients(sentRecipients)
                .failedRecipients(failedRecipients)
                .build();
    }

    private EmailAttachmentDto buildAttachment(MinutesDocumentResultDto document, String fallbackFileName) {
        byte[] bytes = readBytes(document.getFileId());

        String contentType = document.getFormat() == null
                ? "application/octet-stream"
                : document.getFormat().getMimeType();

        return EmailAttachmentDto.builder()
                .fileName(fallbackFileName)
                .contentType(contentType)
                .content(bytes)
                .build();
    }

    private byte[] readBytes(Long fileId) {
        Resource resource = fileStorageService.getFileContent(fileId);
        try (InputStream is = resource.getInputStream()) {
            return is.readAllBytes();
        } catch (IOException e) {
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to read document bytes for email attachment. fileId=" + fileId,
                    e
            );
        }
    }

    private List<String> normalizeRecipients(List<String> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            return List.of();
        }

        Set<String> normalized = new LinkedHashSet<>();
        for (String recipient : recipients) {
            if (recipient == null) {
                continue;
            }
            String value = recipient.trim().toLowerCase(Locale.ROOT);
            if (!value.isEmpty()) {
                normalized.add(value);
            }
        }

        return List.copyOf(normalized);
    }
}
