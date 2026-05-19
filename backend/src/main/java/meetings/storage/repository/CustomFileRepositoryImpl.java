package meetings.storage.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import meetings.storage.entity.FileStatus;
import org.springframework.stereotype.Repository;

/**
 * Custom repository implementation for File entity using CriteriaBuilder.
 * 
 * <p>
 * This class implements custom query methods using CriteriaBuilder for complex
 * queries involving joins across multiple entities.
 * 
 * <p>
 * Implementation details:
 * <ul>
 * <li>Uses CriteriaBuilder for type-safe dynamic queries</li>
 * <li>Handles complex joins: File → SessionRecording → Session → Company</li>
 * <li>Filters by company ID and file status</li>
 * </ul>
 */
@Repository
@RequiredArgsConstructor
public class CustomFileRepositoryImpl implements CustomFileRepository {

    private final EntityManager entityManager;

    @Override
    public Long sumSizeBytesByCompanyId(Long companyId) {
        Long uploadedAudioBytes = sumAvailableRecordingFileBytes(companyId, "file");
        Long streamBackupBytes = sumAvailableRecordingFileBytes(companyId, "streamFile");
        Long generatedDocumentBytes = sumAvailableMinutesDocumentBytes(companyId);
        return uploadedAudioBytes + streamBackupBytes + generatedDocumentBytes;
    }

    private Long sumAvailableRecordingFileBytes(Long companyId, String fileFieldName) {
        String jpql = """
                select coalesce(sum(f.sizeBytes), 0)
                from SessionRecording sr
                join sr.%s f
                join sr.session s
                where s.company.id = :companyId
                  and f.status = :status
                """.formatted(fileFieldName);
        return singleLongResult(jpql, companyId);
    }

    private Long sumAvailableMinutesDocumentBytes(Long companyId) {
        String jpql = """
                select coalesce(sum(f.sizeBytes), 0)
                from MinutesDocument md
                join md.file f, Session s
                where s.id = md.sessionId
                  and s.company.id = :companyId
                  and f.status = :status
                """;
        return singleLongResult(jpql, companyId);
    }

    private Long singleLongResult(String jpql, Long companyId) {
        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class);
        query.setParameter("companyId", companyId);
        query.setParameter("status", FileStatus.AVAILABLE);
        Long result = query.getSingleResult();
        return result == null ? 0L : result;
    }
}
