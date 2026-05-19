package meetings.storage.service;

import meetings.storage.entity.File;
import org.springframework.core.io.Resource;

public interface StreamFileStorageService {

    File prepareStreamFile(Long sessionId, File existingFile);

    File appendPcmChunk(Long sessionId, File existingFile, Long sequence, byte[] pcmChunkBytes);

    File transcodeToWav(Long sessionId, Resource sourceAudio);

    boolean hasReadableAudio(File streamFile);

    File finalizeFile(File streamFile);
}
