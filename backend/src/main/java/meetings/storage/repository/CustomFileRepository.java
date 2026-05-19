package meetings.storage.repository;

/**
 * Custom repository interface for File entity.
 * 
 * <p>
 * This interface defines custom query methods that require complex joins or
 * aggregations.
 * These methods are implemented in {@link CustomFileRepositoryImpl}.
 * 
 * <p>
 * Custom query methods:
 * <ul>
 * <li>sumSizeBytesByCompanyId: Calculate total storage usage for a company</li>
 * </ul>
 */
public interface CustomFileRepository {

    /**
     * Calculates the sum of file sizes for all files owned by a company.
     * 
     * <p>
     * This method joins File → SessionRecording → Session → Company to find all files
     * belonging to a company and sums their sizeBytes.
     * 
     * <p>
     * Only files with status AVAILABLE are included in the calculation.
     * 
     * @param companyId ID of the company (must not be null)
     * @return Sum of file sizes in bytes (0 if no files found)
     */
    Long sumSizeBytesByCompanyId(Long companyId);

}
