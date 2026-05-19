package meetings.bookmark.service;

import meetings.bookmark.config.BookmarkPolicyConfig;
import meetings.bookmark.repository.models.Bookmark;
import meetings.bookmark.repository.BookmarkRepository;
import meetings.bookmark.service.models.BookmarkDto;
import meetings.common.exception.ClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link BookmarkServiceImpl}의 비즈니스 로직을 검증하는 테스트 클래스입니다.
 * 
 * <p>
 * 이 테스트 클래스는 북마크 서비스 구현 클래스의 모든 메서드에 대한 단위 테스트를 포함합니다.
 * {@link BookmarkService} 인터페이스를 구현한 {@link BookmarkServiceImpl} 클래스를 테스트합니다.
 * 
 * <p>
 * 테스트 전략:
 * <ul>
 * <li>Mock 객체를 사용하여 실제 데이터베이스 없이 테스트합니다</li>
 * <li>Given-When-Then 패턴을 사용하여 테스트를 구조화합니다</li>
 * <li>정상 케이스와 예외 케이스를 모두 검증합니다</li>
 * </ul>
 * 
 * <p>
 * 테스트 환경:
 * <ul>
 * <li>{@code @ActiveProfiles("test")}: 테스트 프로파일 사용</li>
 * <li>{@code @MockBean}: 리포지토리를 Mock 객체로 대체</li>
 * <li>{@code @Autowired}: 실제 서비스 구현 객체를 주입 (의존성은 Mock으로 대체됨)</li>
 * <li>{@code @ContextConfiguration}: {@link BookmarkServiceImpl} 구현 클래스를 테스트
 * 컨텍스트에 등록</li>
 * </ul>
 * 
 * <p>
 * Mock 객체란:
 * <ul>
 * <li>실제 객체를 대신하는 가짜 객체입니다</li>
 * <li>테스트에서 원하는 동작을 미리 정의할 수 있습니다</li>
 * <li>실제 데이터베이스나 외부 시스템 없이 빠르게 테스트할 수 있습니다</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { BookmarkServiceImpl.class })
public class BookmarkServiceTest {

    /** 북마크 리포지토리의 Mock 객체 (실제 데이터베이스 대신 사용). */
    @MockBean
    private BookmarkRepository bookmarkRepository;

    /** 북마크 정책 설정의 Mock 객체 (실제 설정 대신 사용). */
    @MockBean
    private BookmarkPolicyConfig bookmarkPolicyConfig;

    /** 테스트 대상인 북마크 서비스 인터페이스 (구현 클래스인 BookmarkServiceImpl이 주입됨). */
    @Autowired
    private BookmarkService bookmarkService;

    /** 테스트에 사용할 사용자 ID. */
    private Long userId;

    /** 테스트에 사용할 상품 ID. */
    private Long productId;

    /** 테스트에 사용할 북마크 객체. */
    private Bookmark bookmark;

    /**
     * 각 테스트 메서드 실행 전에 공통으로 사용할 데이터를 준비합니다.
     * 
     * <p>
     * 이 메서드는 모든 테스트 메서드가 실행되기 전에 자동으로 호출됩니다.
     * 테스트에 필요한 기본 데이터를 초기화합니다.
     */
    @BeforeEach
    public void setUp() {
        userId = 1L;
        productId = 1L;
        bookmark = Bookmark.builder()
                .userId(userId)
                .productId(productId)
                .build();

        // BookmarkPolicyConfig Mock 기본 설정
        when(bookmarkPolicyConfig.getMaxBookmarkCountPerUser()).thenReturn(100);
        when(bookmarkPolicyConfig.isEnableAutoCleanup()).thenReturn(false);
        when(bookmarkPolicyConfig.getAutoCleanupDays()).thenReturn(365);
    }

    /**
     * 북마크 등록 성공 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 동일한 북마크가 존재하지 않는 상황 설정</li>
     * <li><strong>When</strong>: 북마크 등록 메서드 호출</li>
     * <li><strong>Then</strong>: 북마크가 정상적으로 생성되고 반환되는지 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>반환된 DTO가 null이 아님</li>
     * <li>반환된 DTO의 사용자 ID와 상품 ID가 올바름</li>
     * <li>리포지토리의 조회 메서드가 1번 호출됨</li>
     * <li>리포지토리의 저장 메서드가 1번 호출됨</li>
     * </ul>
     */
    @Test
    void testRegisterBookmark_Success() {
        // Given: 중복 북마크 없음, 현재 북마크 개수가 최대 개수 미만
        when(bookmarkRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());
        when(bookmarkRepository.findByUserId(userId)).thenReturn(Collections.emptyList());
        when(bookmarkRepository.save(any(Bookmark.class))).thenReturn(bookmark);

        // When: 북마크 등록
        BookmarkDto result = bookmarkService.registerBookmark(userId, productId);

        // Then: 정상적으로 생성됨
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getProductId()).isEqualTo(productId);

        verify(bookmarkRepository, times(1)).findByUserIdAndProductId(userId, productId);
        verify(bookmarkRepository, times(1)).findByUserId(userId);
        verify(bookmarkRepository, times(1)).save(any(Bookmark.class));
    }

    /**
     * 중복 북마크 등록 시도 시 예외 발생 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 동일한 사용자가 동일한 상품을 이미 북마크한 상황 설정</li>
     * <li><strong>When</strong>: 동일한 북마크를 다시 등록하려고 시도</li>
     * <li><strong>Then</strong>: {@link ClientException}이 발생하고 적절한 메시지가 포함되는지
     * 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>{@link ClientException}이 발생함</li>
     * <li>예외 메시지에 "already bookmarked"가 포함됨</li>
     * <li>리포지토리의 조회 메서드가 1번 호출됨</li>
     * <li>리포지토리의 저장 메서드가 호출되지 않음 (예외로 인해 중단됨)</li>
     * </ul>
     */
    @Test
    void testRegisterBookmark_AlreadyBookmarked() {
        when(bookmarkRepository.findByUserIdAndProductId(userId, productId))
                .thenReturn(Optional.of(bookmark));

        ClientException exception = assertThrows(ClientException.class,
                () -> bookmarkService.registerBookmark(userId, productId));

        assertThat(exception.getMessage()).contains("already bookmarked");

        verify(bookmarkRepository, times(1)).findByUserIdAndProductId(userId, productId);
        verify(bookmarkRepository, times(0)).save(any(Bookmark.class));
    }

    /**
     * 최대 북마크 개수 초과 시 예외 발생 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 사용자가 이미 최대 북마크 개수만큼 북마크한 상황 설정</li>
     * <li><strong>When</strong>: 새로운 북마크를 등록하려고 시도</li>
     * <li><strong>Then</strong>: {@link ClientException}이 발생하고 적절한 메시지가 포함되는지
     * 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>{@link ClientException}이 발생함</li>
     * <li>예외 메시지에 "maximum bookmark count exceeded"가 포함됨</li>
     * <li>리포지토리의 조회 메서드가 호출됨</li>
     * <li>리포지토리의 저장 메서드가 호출되지 않음 (예외로 인해 중단됨)</li>
     * </ul>
     */
    @Test
    void testRegisterBookmark_MaxCountExceeded() {
        // Given: 최대 개수만큼 북마크가 이미 존재
        int maxCount = 100;
        when(bookmarkPolicyConfig.getMaxBookmarkCountPerUser()).thenReturn(maxCount);
        when(bookmarkRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());

        // 최대 개수만큼 북마크 리스트 생성 (100개)
        List<Bookmark> existingBookmarks = Collections.nCopies(maxCount, bookmark);
        when(bookmarkRepository.findByUserId(userId)).thenReturn(existingBookmarks);

        // When: 새로운 북마크 등록 시도
        ClientException exception = assertThrows(ClientException.class,
                () -> bookmarkService.registerBookmark(userId, productId));

        // Then: 최대 개수 초과 예외 발생
        assertThat(exception.getMessage()).contains("maximum bookmark count exceeded");

        verify(bookmarkRepository, times(1)).findByUserIdAndProductId(userId, productId);
        verify(bookmarkRepository, times(1)).findByUserId(userId);
        verify(bookmarkRepository, times(0)).save(any(Bookmark.class));
    }

    /**
     * 북마크 삭제 성공 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 삭제할 북마크가 존재하는 상황 설정</li>
     * <li><strong>When</strong>: 북마크 삭제 메서드 호출</li>
     * <li><strong>Then</strong>: 북마크가 정상적으로 삭제되는지 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>리포지토리의 조회 메서드가 1번 호출됨</li>
     * <li>리포지토리의 삭제 메서드가 1번 호출됨</li>
     * <li>예외가 발생하지 않음</li>
     * </ul>
     */
    @Test
    void testRemoveBookmark_Success() {
        when(bookmarkRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.of(bookmark));

        bookmarkService.removeBookmark(userId, productId);

        verify(bookmarkRepository, times(1)).findByUserIdAndProductId(userId, productId);
        verify(bookmarkRepository, times(1)).delete(bookmark);
    }

    /**
     * 존재하지 않는 북마크 삭제 시도 시 예외 발생 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 삭제할 북마크가 존재하지 않는 상황 설정</li>
     * <li><strong>When</strong>: 존재하지 않는 북마크를 삭제하려고 시도</li>
     * <li><strong>Then</strong>: {@link ClientException}이 발생하고 적절한 메시지가 포함되는지
     * 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>{@link ClientException}이 발생함</li>
     * <li>예외 메시지에 "bookmark not found"가 포함됨</li>
     * <li>리포지토리의 조회 메서드가 1번 호출됨</li>
     * <li>리포지토리의 삭제 메서드가 호출되지 않음 (예외로 인해 중단됨)</li>
     * </ul>
     */
    @Test
    void testRemoveBookmark_NotFound() {
        when(bookmarkRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());

        ClientException exception = assertThrows(ClientException.class,
                () -> bookmarkService.removeBookmark(userId, productId));
        assertThat(exception.getMessage()).contains("bookmark not found");
        verify(bookmarkRepository, times(1)).findByUserIdAndProductId(userId, productId);
        verify(bookmarkRepository, times(0)).delete(any(Bookmark.class));
    }

    /**
     * 사용자의 북마크 목록 조회 성공 케이스를 테스트합니다.
     * 
     * <p>
     * 테스트 시나리오 (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: 사용자가 저장한 북마크가 존재하는 상황 설정</li>
     * <li><strong>When</strong>: 북마크 목록 조회 메서드 호출</li>
     * <li><strong>Then</strong>: 북마크 목록이 정상적으로 반환되는지 검증</li>
     * </ol>
     * 
     * <p>
     * 검증 내용:
     * <ul>
     * <li>반환된 목록의 크기가 1임</li>
     * <li>반환된 북마크의 사용자 ID가 올바름</li>
     * <li>리포지토리의 조회 메서드가 1번 호출됨</li>
     * </ul>
     */
    @Test
    void testGetBookmarks_Success() {

        when(bookmarkRepository.findByUserId(userId)).thenReturn(Collections.singletonList(bookmark));

        List<BookmarkDto> bookmarks = bookmarkService.getBookmarks(userId);

        assertThat(bookmarks).hasSize(1);
        assertThat(bookmarks.get(0).getUserId()).isEqualTo(userId);
        verify(bookmarkRepository, times(1)).findByUserId(userId);
    }
}
