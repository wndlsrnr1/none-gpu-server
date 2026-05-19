package meetings.notice.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.UserType;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.repository.NoticeCategoryRepository;
import meetings.notice.repository.NoticeRepository;
import meetings.notice.service.model.NoticeCreateRequestDto;
import meetings.notice.service.model.NoticeDto;
import meetings.notice.service.model.NoticeUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for notice use cases.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NoticeServiceImpl implements NoticeService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "publishedAt", "createdAt", "updatedAt", "title", "isPinned");
    private static final String GENERATED_PUBLIC_ID_PREFIX = "notice-";
    private static final int GENERATED_PUBLIC_ID_RANDOM_LENGTH = 12;
    private static final int MAX_PUBLIC_ID_GENERATION_ATTEMPTS = 5;

    private final NoticeRepository noticeRepository;
    private final NoticeCategoryRepository noticeCategoryRepository;

    @Override
    public NoticeDto create(NoticeCreateRequestDto request, Long createdById) {
        String publicId = resolvePublicId(request.getPublicId());

        NoticeCategory category = resolveCategory(request.getCategoryId(), request.getCategory());
        Notice notice = Notice.builder()
                .publicId(publicId)
                .title(request.getTitle())
                .summary(request.getSummary())
                .content(joinContent(request.getContent()))
                .category(category)
                .audience(request.getAudience())
                .isPinned(request.getIsPinned())
                .isNew(request.getIsNew())
                .publishedAt(request.getPublishedAt() != null ? request.getPublishedAt() : LocalDateTime.now())
                .createdById(createdById)
                .updatedById(createdById)
                .build();

        return NoticeDto.of(noticeRepository.save(notice));
    }

    @Override
    public NoticeDto update(String publicId, NoticeUpdateRequestDto request) {
        return update(publicId, request, null);
    }

    @Override
    public NoticeDto update(String publicId, NoticeUpdateRequestDto request, Long updatedById) {
        Notice notice = findNotice(publicId);
        NoticeCategory category = resolveCategory(request.getCategoryId(), request.getCategory());
        notice.update(
                request.getTitle(),
                request.getSummary(),
                joinContent(request.getContent()),
                category,
                request.getAudience(),
                request.getIsPinned(),
                request.getIsNew(),
                request.getPublishedAt() != null ? request.getPublishedAt() : notice.getPublishedAt(),
                updatedById);
        return NoticeDto.of(notice);
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeDto getPublicNotice(String publicId, UserType userType) {
        Notice notice = findNotice(publicId);
        if (notice.getAudience() == NoticeAudience.ADMIN && userType != UserType.ADMIN) {
            throw new ClientException(ErrorCode.NOTICE_NOT_FOUND,
                    "Notice not found. publicId=%s".formatted(publicId));
        }
        return NoticeDto.of(notice);
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeDto getAdminNotice(String publicId) {
        return NoticeDto.of(findNotice(publicId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NoticeDto> listPublicNotices(
            String category,
            String keyword,
            UserType userType,
            Pageable pageable) {
        validateSortFields(pageable);
        Set<NoticeAudience> visibleAudiences = userType == UserType.ADMIN
                ? Set.of(NoticeAudience.ALL, NoticeAudience.USER, NoticeAudience.ADMIN)
                : Set.of(NoticeAudience.ALL, NoticeAudience.USER);

        return noticeRepository.findAllForPublic(normalizeOptionalCode(category), keyword, visibleAudiences, pageable)
                .map(NoticeDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NoticeDto> listAdminNotices(
            String category,
            NoticeAudience audience,
            String keyword,
            Boolean isPinned,
            Pageable pageable) {
        validateSortFields(pageable);
        return noticeRepository.findAllForAdmin(normalizeOptionalCode(category), audience, keyword, isPinned, pageable)
                .map(NoticeDto::of);
    }

    @Override
    public void delete(String publicId) {
        Notice notice = findNotice(publicId);
        noticeRepository.delete(notice);
    }

    @Override
    public void bulkDelete(List<String> publicIds) {
        List<Notice> notices = noticeRepository.findAllByPublicIdIn(publicIds);
        noticeRepository.deleteAll(notices);
    }

    private Notice findNotice(String publicId) {
        return noticeRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOTICE_NOT_FOUND,
                        "Notice not found. publicId=%s".formatted(publicId)));
    }

    private String resolvePublicId(String requestedPublicId) {
        if (requestedPublicId != null && !requestedPublicId.isBlank()) {
            ensurePublicIdAvailable(requestedPublicId);
            return requestedPublicId;
        }

        return generatePublicId();
    }

    private String generatePublicId() {
        for (int attempt = 0; attempt < MAX_PUBLIC_ID_GENERATION_ATTEMPTS; attempt++) {
            String candidate = GENERATED_PUBLIC_ID_PREFIX + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, GENERATED_PUBLIC_ID_RANDOM_LENGTH);
            if (!noticeRepository.existsByPublicId(candidate)) {
                return candidate;
            }
        }

        throw new ClientException(ErrorCode.BAD_REQUEST, "Unable to generate unique notice publicId.");
    }

    private void ensurePublicIdAvailable(String publicId) {
        if (noticeRepository.existsByPublicId(publicId)) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Notice publicId already exists: %s".formatted(publicId));
        }
    }

    private NoticeCategory resolveCategory(Long categoryId, String categoryCode) {
        if (categoryId != null) {
            NoticeCategory category = findCategory(categoryId);
            String normalizedCode = normalizeOptionalCode(categoryCode);
            if (normalizedCode != null && !category.getCode().equals(normalizedCode)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Notice categoryId and category code do not match. categoryId=%s, category=%s"
                                .formatted(categoryId, categoryCode));
            }
            return category;
        }

        String normalizedCode = normalizeOptionalCode(categoryCode);
        if (normalizedCode == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Notice category is required.");
        }

        return noticeCategoryRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new ClientException(ErrorCode.NOTICE_CATEGORY_NOT_FOUND,
                        "Notice category not found. category=%s".formatted(normalizedCode)));
    }

    private NoticeCategory findCategory(Long categoryId) {
        return noticeCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOTICE_CATEGORY_NOT_FOUND,
                        "Notice category not found. categoryId=%s".formatted(categoryId)));
    }

    private String joinContent(List<String> content) {
        return content.stream()
                .map(String::trim)
                .filter(paragraph -> !paragraph.isBlank())
                .reduce((left, right) -> left + "\n\n" + right)
                .orElse("");
    }

    private String normalizeOptionalCode(String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return null;
        }
        return categoryCode.trim().toUpperCase(Locale.ROOT);
    }

    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return;
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(field, ALLOWED_SORT_FIELDS));
            }
        });
    }
}
