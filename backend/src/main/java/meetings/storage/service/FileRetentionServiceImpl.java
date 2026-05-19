package meetings.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.storage.config.StorageRetentionPolicyConfig;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileRetentionServiceImpl implements FileRetentionService {

    private final FileRepository fileRepository;
    private final FileStorageService fileStorageService;
    private final StorageRetentionPolicyConfig policyConfig;

    @Override
    public void cleanupExpiredFiles() {
        Pageable pageable = PageRequest.of(0, policyConfig.getBatchSize());
        LocalDateTime cleanupStartedAt = LocalDateTime.now(ZoneId.of(policyConfig.getZone()));
        LocalDateTime cutoff = cleanupStartedAt
                .minusDays(policyConfig.getRetentionDays());

        retryPhysicalDeletion(cleanupStartedAt, pageable);
        softDeleteExpiredFiles(cutoff, pageable);
    }

    private void softDeleteExpiredFiles(LocalDateTime cutoff, Pageable pageable) {
        Page<File> expiredFiles = fileRepository
                .findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
                        FileStatus.AVAILABLE,
                        cutoff,
                        policyConfig.getPathPrefix(),
                        pageable);

        for (File file : expiredFiles.getContent()) {
            try {
                fileStorageService.deleteFile(file.getId());
            } catch (Exception e) {
                log.error("Failed to soft delete expired file. fileId={}", file.getId(), e);
            }
        }
    }

    private void retryPhysicalDeletion(LocalDateTime cleanupStartedAt, Pageable pageable) {
        Page<File> deletedFiles = fileRepository
                .findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
                        FileStatus.DELETED,
                        cleanupStartedAt,
                        pageable);

        for (File file : deletedFiles.getContent()) {
            try {
                fileStorageService.deleteDeletedFileContent(file.getId());
            } catch (Exception e) {
                log.error("Failed to delete physical file content. fileId={}", file.getId(), e);
            }
        }
    }
}
