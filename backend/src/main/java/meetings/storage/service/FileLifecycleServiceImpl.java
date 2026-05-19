package meetings.storage.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.model.FileDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class FileLifecycleServiceImpl implements FileLifecycleService {

    private final FileRepository fileRepository;

    @Override
    @Transactional(readOnly = true)
    public File requireAvailableFile(Long fileId, String resourceName) {
        return findAvailableFile(fileId)
                .orElseThrow(() -> unavailable(resourceName, fileId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<File> findAvailableFile(Long fileId) {
        if (fileId == null) {
            return Optional.empty();
        }
        return fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Override
    public File requireAvailableReference(File file, String resourceName) {
        if (!isAvailable(file)) {
            Long fileId = file == null ? null : file.getId();
            throw unavailable(resourceName, fileId);
        }
        return file;
    }

    @Override
    public boolean isAvailable(File file) {
        return file != null && FileStatus.AVAILABLE.equals(file.getStatus());
    }

    @Override
    public FileDto toAvailableDto(File file, String resourceName) {
        return FileDto.of(requireAvailableReference(file, resourceName));
    }

    @Override
    public File saveMetadata(File file) {
        return fileRepository.save(file);
    }

    @Override
    public void updateDuration(File file, Long durationSec) {
        if (!isAvailable(file)) {
            return;
        }
        file.setDurationSec(durationSec);
        fileRepository.save(file);
    }

    @Override
    @Transactional(readOnly = true)
    public long getSessionArtifactStorageBytes(Long companyId) {
        Long sum = fileRepository.sumSizeBytesByCompanyId(companyId);
        return sum != null ? sum : 0L;
    }

    private ClientException unavailable(String resourceName, Long fileId) {
        String label = resourceName == null || resourceName.isBlank() ? "File" : resourceName;
        return new ClientException(ErrorCode.NOT_FOUND, "%s not found. fileId=%s".formatted(label, fileId));
    }
}
