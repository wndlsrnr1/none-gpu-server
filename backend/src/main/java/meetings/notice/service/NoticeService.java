package meetings.notice.service;

import meetings.accounts.entity.UserType;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.service.model.NoticeCreateRequestDto;
import meetings.notice.service.model.NoticeDto;
import meetings.notice.service.model.NoticeUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service contract for notice use cases.
 */
public interface NoticeService {

    NoticeDto create(NoticeCreateRequestDto request, Long createdById);

    NoticeDto update(String publicId, NoticeUpdateRequestDto request);

    NoticeDto update(String publicId, NoticeUpdateRequestDto request, Long updatedById);

    NoticeDto getPublicNotice(String publicId, UserType userType);

    NoticeDto getAdminNotice(String publicId);

    Page<NoticeDto> listPublicNotices(
            String category,
            String keyword,
            UserType userType,
            Pageable pageable);

    Page<NoticeDto> listAdminNotices(
            String category,
            NoticeAudience audience,
            String keyword,
            Boolean isPinned,
            Pageable pageable);

    void delete(String publicId);

    void bulkDelete(List<String> publicIds);
}
