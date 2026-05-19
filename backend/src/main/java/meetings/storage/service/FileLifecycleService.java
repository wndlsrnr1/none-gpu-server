package meetings.storage.service;

import meetings.storage.entity.File;
import meetings.storage.service.model.FileDto;

import java.util.Optional;

public interface FileLifecycleService {

    File requireAvailableFile(Long fileId, String resourceName);

    Optional<File> findAvailableFile(Long fileId);

    File requireAvailableReference(File file, String resourceName);

    boolean isAvailable(File file);

    FileDto toAvailableDto(File file, String resourceName);

    File saveMetadata(File file);

    void updateDuration(File file, Long durationSec);

    long getSessionArtifactStorageBytes(Long companyId);
}
