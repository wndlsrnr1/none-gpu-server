package meetings.storage.service;

import meetings.storage.config.StorageRetentionPolicyConfig;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileRetentionServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FileStorageService fileStorageService;

    private FileRetentionService fileRetentionService;

    @BeforeEach
    void setUp() {
        StorageRetentionPolicyConfig policyConfig = new StorageRetentionPolicyConfig(
                "Asia/Seoul",
                7,
                100,
                "sessions/"
        );
        fileRetentionService = new FileRetentionServiceImpl(fileRepository, fileStorageService, policyConfig);
    }

    @Test
    @DisplayName("7일보다 오래된 session 경로 AVAILABLE 파일을 soft delete 대상으로 처리한다")
    void cleanupExpiredFiles_softDeletesExpiredSessionFiles() {
        File oldSessionFile = sessionFile(1L, "sessions/10/audio.wav", FileStatus.AVAILABLE);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(oldSessionFile)));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        fileRetentionService.cleanupExpiredFiles();

        ArgumentCaptor<LocalDateTime> cutoffCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(fileRepository).findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                cutoffCaptor.capture(),
                eq("sessions/"),
                any(Pageable.class));
        assertThat(cutoffCaptor.getValue()).isBefore(LocalDateTime.now().minusDays(6));
        verify(fileStorageService).deleteFile(1L);
    }

    @Test
    @DisplayName("session 외 경로는 retention 조회 prefix에 포함하지 않는다")
    void cleanupExpiredFiles_usesSessionPathPrefixOnly() {
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService, never()).deleteFile(any());
    }

    @Test
    @DisplayName("이미 DELETED인 파일은 soft delete 대상에서 제외하고 물리 삭제 재시도 대상으로 처리한다")
    void cleanupExpiredFiles_retriesPhysicalDeleteForDeletedFiles() {
        File deletedFile = sessionFile(2L, "sessions/11/minutes-documents/result.pdf", FileStatus.DELETED);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(deletedFile)));

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService, never()).deleteFile(2L);
        verify(fileStorageService).deleteDeletedFileContent(2L);
    }

    @Test
    @DisplayName("session 외 경로의 DELETED 파일도 물리 삭제 재시도 대상으로 처리한다")
    void cleanupExpiredFiles_retriesPhysicalDeleteForDeletedNonSessionFiles() {
        File deletedTemplateLogo = sessionFile(
                8L,
                "companies/1/templates/2/logos/logo.png",
                FileStatus.DELETED);
        File deletedMinutesLogo = sessionFile(
                9L,
                "minutes/3/logos/logo.png",
                FileStatus.DELETED);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(deletedTemplateLogo, deletedMinutesLogo)));

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService).deleteDeletedFileContent(8L);
        verify(fileStorageService).deleteDeletedFileContent(9L);
        verify(fileStorageService, never()).deleteFile(8L);
        verify(fileStorageService, never()).deleteFile(9L);
    }

    @Test
    @DisplayName("같은 cleanup 실행에서 soft delete된 파일은 물리 삭제 재시도 대상에서 제외한다")
    void cleanupExpiredFiles_excludesFilesDeletedDuringSameCleanupFromPhysicalRetry() {
        File oldSessionFile = sessionFile(5L, "sessions/14/audio.wav", FileStatus.AVAILABLE);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(oldSessionFile)));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService).deleteFile(5L);
        verify(fileStorageService, never()).deleteDeletedFileContent(5L);
    }

    @Test
    @DisplayName("한 파일의 soft delete 실패가 다음 파일 처리를 막지 않는다")
    void cleanupExpiredFiles_continuesWhenSoftDeleteFails() {
        File firstExpired = sessionFile(6L, "sessions/15/audio.wav", FileStatus.AVAILABLE);
        File secondExpired = sessionFile(7L, "sessions/16/audio.wav", FileStatus.AVAILABLE);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(firstExpired, secondExpired)));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        doThrow(new RuntimeException("database unavailable"))
                .when(fileStorageService).deleteFile(6L);

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService).deleteFile(6L);
        verify(fileStorageService).deleteFile(7L);
    }

    @Test
    @DisplayName("한 파일의 물리 삭제 실패가 다음 파일 처리를 막지 않는다")
    void cleanupExpiredFiles_continuesWhenPhysicalDeleteFails() {
        File firstDeleted = sessionFile(3L, "sessions/12/audio.wav", FileStatus.DELETED);
        File secondDeleted = sessionFile(4L, "sessions/13/audio.wav", FileStatus.DELETED);
        when(fileRepository.findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                eq(FileStatus.AVAILABLE),
                any(LocalDateTime.class),
                eq("sessions/"),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(fileRepository.findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                eq(FileStatus.DELETED),
                any(LocalDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(firstDeleted, secondDeleted)));
        doThrow(new RuntimeException("storage unavailable"))
                .when(fileStorageService).deleteDeletedFileContent(3L);

        fileRetentionService.cleanupExpiredFiles();

        verify(fileStorageService).deleteDeletedFileContent(3L);
        verify(fileStorageService).deleteDeletedFileContent(4L);
    }

    private File sessionFile(Long id, String filePath, FileStatus status) {
        File file = File.builder()
                .filePath(filePath)
                .sizeBytes(10L)
                .extension("wav")
                .status(status)
                .deletedAt(status == FileStatus.DELETED ? LocalDateTime.now().minusDays(1) : null)
                .build();
        file.setId(id);
        file.setCreatedAt(LocalDateTime.now().minusDays(8));
        return file;
    }
}
