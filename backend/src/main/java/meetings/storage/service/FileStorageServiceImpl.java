package meetings.storage.service;

import meetings.common.exception.ServerException;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.config.StoragePolicyConfig;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.model.FileDto;
import meetings.storage.util.AudioMetadataExtractor;
import meetings.storage.util.FileStorageUtils;
import meetings.storage.util.FileTypeClassifier;
import meetings.storage.util.SessionFilePathParser;
import meetings.storage.validator.FileValidator;
import meetings.wallet.service.WalletStorageService;
import meetings.wallet.validator.WalletStorageValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Service implementation class for handling file storage-related business
 * logic.
 * 
 * <p>
 * This class is an implementation of the {@link FileStorageService} interface,
 * implementing business logic such as file saving, retrieval, and deletion.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>File storage and retrieval from filesystem</li>
 * <li>File metadata management in database</li>
 * <li>Transaction management (ensuring data consistency between filesystem and
 * database)</li>
 * <li>File validation and business rules</li>
 * </ul>
 * 
 * <p>
 * Transaction strategy:
 * <ul>
 * <li>File save: Filesystem save → Database save (if DB fails, cleanup
 * filesystem)</li>
 * <li>File delete: Soft delete in database → physical content delete after commit</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class FileStorageServiceImpl implements FileStorageService {

    private final FileRepository fileRepository;
    private final FileValidator fileValidator;
    private final StoragePaths storagePaths;
    private final StoragePolicyConfig policyConfig;
    private final WalletStorageValidator walletStorageValidator;
    private final WalletStorageService walletStorageService;
    private final SessionRepository sessionRepository;
    private final PlatformTransactionManager transactionManager;

    @Override
    @Transactional
    public FileDto saveFile(MultipartFile file, String filePath) {
        fileValidator.validateFileSize(file, policyConfig.getMaxFileSize());
        fileValidator.validateFileExtension(file.getOriginalFilename(), policyConfig.getAllowedExtensions());

        // Extract companyId from filePath (if it's a session file)
        Long companyId = extractCompanyIdFromFilePath(filePath);
        
        // Validate storage before save (only for subscribed companies)
        if (companyId != null) {
            String extension = FileStorageUtils.extractFileExtension(file.getOriginalFilename());
            // Only validate if file type should be charged
            if (FileTypeClassifier.shouldChargeStorage(extension)) {
                walletStorageValidator.validateStorageBeforeSave(companyId, file.getSize());
            }
        }

        Path targetPath = storagePaths.root().resolve(filePath);

        try (java.io.InputStream inputStream = file.getInputStream()) {
            FileStorageUtils.ensureDirectoryExists(targetPath.getParent());
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to save file to storage. filePath=%s".formatted(filePath), e);
        }

        try {
            // Extract file extension
            String extension = FileStorageUtils.extractFileExtension(file.getOriginalFilename());

            // Extract audio duration if it's an audio file
            Long durationSec = null;
            if (FileTypeClassifier.isAudioFile(extension)) {
                log.info("Extracting duration from audio file. filePath={}, extension={}", filePath, extension);
                durationSec = AudioMetadataExtractor.extractDuration(targetPath);
                log.info("Extracted duration from audio file. filePath={}, durationSec={}", filePath, durationSec);
            }

            File fileEntity = File.builder()
                    .filePath(filePath)
                    .sizeBytes(file.getSize())
                    .extension(extension)
                    .durationSec(durationSec)
                    .build();

            File savedFile = fileRepository.save(fileEntity);
            
            // Deduct storage after save (only for subscribed companies and chargeable file types)
            if (companyId != null && FileTypeClassifier.shouldChargeStorage(extension)) {
                try {
                    walletStorageService.deductStorageForFile(companyId, savedFile.getId());
                } catch (Exception e) {
                    // Log but don't fail file save
                    log.error("Failed to deduct storage for file {}. companyId={}, error={}",
                            savedFile.getId(), companyId, e.getMessage());
                }
            }
            
            return FileDto.of(savedFile);
        } catch (Exception e) {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException ioException) {
                // Log only
            }
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to save file metadata. filePath=%s".formatted(filePath), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FileDto getFile(Long fileId) {
        File file = fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "File not found. fileId=%s".formatted(fileId)));

        return FileDto.of(file);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getFileContent(Long fileId) {
        File file = fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "File not found. fileId=%s".formatted(fileId)));

        Path filePath = storagePaths.root().resolve(file.getFilePath());

        // Check if file exists in filesystem
        if (!Files.exists(filePath)) {
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "File not found in storage. filePath=%s".formatted(file.getFilePath()));
        }

        return new FileSystemResource(filePath);
    }

    @Override
    @Transactional
    public void deleteFile(Long fileId) {
        File file = fileRepository.findById(fileId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "File not found. fileId=%s".formatted(fileId)));

        String filePath = file.getFilePath();
        Long companyId = extractCompanyIdFromFilePath(filePath);
        
        if (FileStatus.AVAILABLE.equals(file.getStatus())
                && companyId != null && file.getExtension() != null
                && FileTypeClassifier.shouldChargeStorage(file.getExtension())) {
            try {
                walletStorageService.returnStorageForFile(companyId, fileId);
            } catch (Exception e) {
                // Log but don't fail file delete
                log.error("Failed to return storage for file {}. companyId={}, error={}",
                        fileId, companyId, e.getMessage());
            }
        }

        if (FileStatus.DELETED.equals(file.getStatus()) && file.getPhysicalDeletedAt() != null) {
            return;
        }

        if (FileStatus.AVAILABLE.equals(file.getStatus())) {
            file.markDeleted(LocalDateTime.now());
        }

        registerPhysicalDeletionAfterCommit(fileId);
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void deleteDeletedFileContent(Long fileId) {
        DeletedFileContentTarget target = findDeletedFileContentTarget(fileId);
        if (target == null) {
            return;
        }

        deletePhysicalFileContent(target.filePath());
        markPhysicalDeleted(fileId);
    }

    private void deletePhysicalFileContent(String filePath) {
        Path targetPath = storagePaths.root().resolve(filePath);
        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to delete file from storage. filePath=%s".formatted(filePath), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileDto> listFilesByPathPrefix(String pathPrefix) {
        if (pathPrefix == null || pathPrefix.isBlank()) {
            return List.of();
        }

        List<File> files = fileRepository.findByFilePathStartingWithAndStatus(pathPrefix, FileStatus.AVAILABLE);
        return files.stream()
                .map(FileDto::of)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean existsFile(Long fileId) {
        if (fileId == null) {
            return false;
        }
        return fileRepository.existsByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsFileInStorage(Long fileId) {
        if (fileId == null) {
            return false;
        }

        File file = fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE).orElse(null);
        if (file == null || file.getFilePath() == null) {
            return false;
        }

        Path path = storagePaths.root().resolve(file.getFilePath());
        return Files.exists(path);
    }

    @Override
    public String getMediaUrl(String filePath) {
        if (filePath == null) {
            return null;
        }
        String prefix = policyConfig.getMediaUrlPrefix();
        // Ensure prefix ends with / and filePath doesn't start with /
        if (prefix.endsWith("/")) {
            return prefix + (filePath.startsWith("/") ? filePath.substring(1) : filePath);
        } else {
            return prefix + "/" + (filePath.startsWith("/") ? filePath.substring(1) : filePath);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long getTotalAudioStorageBytes(Long companyId) {
        Long sum = fileRepository.sumSizeBytesByCompanyId(companyId);
        return sum != null ? sum : 0L;
    }

    @Override
    public FileDto putFile(Long existingFileId, MultipartFile newFile, String basePath) {
        // Validate transaction context - must be called within an active transaction
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException(
                    "putFile() must be called within an active transaction. " +
                            "Ensure the calling method is annotated with @Transactional.");
        }

        // Generate UUID-prefixed filename to avoid collisions
        String originalFilename = newFile.getOriginalFilename();
        String uuid = UUID.randomUUID().toString();
        String newFileName = uuid + "_" + originalFilename;

        // Construct full file path
        String fullPath = basePath.endsWith("/") ? basePath + newFileName : basePath + "/" + newFileName;

        // Save the new file using existing saveFile method
        FileDto savedFile = saveFile(newFile, fullPath);

        if (existingFileId != null) {
            deleteFile(existingFileId);
        }

        return savedFile;
    }

    /**
     * Registers physical file deletion after transaction commits.
     *
     * <p>
     * This method registers a TransactionSynchronization that will delete the old file
     * only after the current transaction successfully commits. This ensures data consistency
     * between the filesystem and database.
     *
     * <p>
     * If the transaction rolls back, the deletion is not performed, preventing
     * data loss.
     *
     * @param fileId ID of the file to delete from physical storage after commit
     */
    private void registerPhysicalDeletionAfterCommit(Long fileId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteDeletedFileContentSafely(fileId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteDeletedFileContentSafely(fileId);
            }

            @Override
            public void afterCompletion(int status) {
                if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                    log.debug("Transaction rolled back, physical file deletion skipped. fileId={}", fileId);
                }
            }
        });
    }

    private void deleteDeletedFileContentSafely(Long fileId) {
        try {
            deleteDeletedFileContent(fileId);
            log.debug("Deleted physical file content. fileId={}", fileId);
        } catch (Exception e) {
            log.error("Failed to delete physical file content. fileId={}", fileId, e);
        }
    }

    private DeletedFileContentTarget findDeletedFileContentTarget(Long fileId) {
        return executeInNewTransaction(() -> {
            File file = fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)
                    .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                            "Deleted file not found. fileId=%s".formatted(fileId)));
            if (file.getPhysicalDeletedAt() != null) {
                return null;
            }
            return new DeletedFileContentTarget(file.getFilePath());
        });
    }

    private void markPhysicalDeleted(Long fileId) {
        executeInNewTransaction(() -> {
            File file = fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)
                    .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                            "Deleted file not found. fileId=%s".formatted(fileId)));
            if (file.getPhysicalDeletedAt() == null) {
                file.markPhysicalDeleted(LocalDateTime.now());
            }
            return null;
        });
    }

    private <T> T executeInNewTransaction(Supplier<T> action) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return transactionTemplate.execute(status -> action.get());
    }

    private record DeletedFileContentTarget(String filePath) {
    }

    /**
     * Extracts company ID from file path.
     * 
     * <p>
     * This method extracts the session ID from file paths in the format
     * "sessions/{sessionId}/audio.{ext}" and retrieves the company ID from the session.
     * 
     * <p>
     * Returns null if:
     * <ul>
     * <li>File path doesn't match the session file pattern</li>
     * <li>Session is not found</li>
     * </ul>
     * 
     * @param filePath File path (must not be null)
     * @return Company ID if file is a session file, null otherwise
     */
    private Long extractCompanyIdFromFilePath(String filePath) {
        if (filePath == null) {
            return null;
        }

        // Extract sessionId from filePath using SessionFilePathParser
        Optional<Long> sessionIdOpt = SessionFilePathParser.extractSessionId(filePath);
        if (sessionIdOpt.isEmpty()) {
            // Not a session file
            return null;
        }

        Long sessionId = sessionIdOpt.get();
        Session session = sessionRepository.findById(sessionId)
                .orElse(null);
        
        if (session == null || session.getCompany() == null) {
            return null;
        }
        
        return session.getCompany().getId();
    }
}
