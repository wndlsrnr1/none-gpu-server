package meetings.stt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * SttProvider entity representing STT provider configuration.
 * 
 * <p>
 * This entity stores configuration for different STT providers (e.g., Weble, Google, Azure).
 * It allows dynamic configuration management through database instead of application properties.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>Provider-based: Each provider has its own configuration</li>
 * <li>Active status: Only active providers are used</li>
 * <li>Flexible configuration: Supports different provider types with various settings</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>name: Display name of the provider (e.g., "Weble", "Google", "Azure")</li>
 * <li>sttProvider: Provider type identifier (e.g., "weble", "google", "azure")</li>
 * <li>url: API endpoint URL for the provider</li>
 * <li>secretKey: API authentication key (nullable, if required)</li>
 * <li>isActive: Whether this provider is currently active</li>
 * </ul>
 */
@Entity
@Table(name = "stt_providers", indexes = {
        @Index(name = "idx_stt_provider_active", columnList = "is_active"),
        @Index(name = "idx_stt_provider_type", columnList = "stt_provider")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SttProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Display name of the provider.
     * 
     * <p>
     * This field stores the human-readable name of the provider.
     * Example: "Weble", "Google Cloud Speech-to-Text", "Azure Speech Services"
     */
    @Column(nullable = false, length = 255)
    private String name;

    /**
     * Provider type identifier.
     * 
     * <p>
     * This field stores the unique identifier for the provider type.
     * Used to distinguish between different providers in the system.
     * Example: "weble", "google", "azure"
     */
    @Column(name = "stt_provider", nullable = false, length = 100)
    private String sttProvider;

    /**
     * API endpoint URL.
     * 
     * <p>
     * This field stores the base URL for the STT provider's API.
     * Example: "https://example.com/ai/api/v1/stt/sync/file"
     */
    @Column(nullable = false, length = 500)
    private String url;

    /**
     * API authentication secret key.
     * 
     * <p>
     * This field stores the secret key or API key required for authentication
     * with the provider's API. May be null if the provider doesn't require authentication.
     */
    @Column(name = "secret_key", nullable = true, length = 500)
    private String secretKey;

    /**
     * Whether this provider is currently active.
     * 
     * <p>
     * Only active providers are used for STT conversion.
     * Default value is true.
     */
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    /**
     * Time when the provider configuration was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the provider configuration was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public SttProvider(String name, String sttProvider, String url, String secretKey, Boolean isActive) {
        this.name = name;
        this.sttProvider = sttProvider;
        this.url = url;
        this.secretKey = secretKey;
        this.isActive = isActive != null ? isActive : true;
    }

    /**
     * Sets the ID of the provider.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the provider ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Provider ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the display name of the provider.
     * 
     * @param name Provider name to set (must not be null)
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets the provider type identifier.
     * 
     * @param sttProvider Provider type identifier to set (must not be null)
     */
    public void setSttProvider(String sttProvider) {
        this.sttProvider = sttProvider;
    }

    /**
     * Sets the API endpoint URL.
     * 
     * @param url API URL to set (must not be null)
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Sets the API authentication secret key.
     * 
     * @param secretKey Secret key to set (may be null)
     */
    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    /**
     * Sets the active status of the provider.
     * 
     * @param isActive Active status to set (must not be null)
     */
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    /**
     * Sets the creation timestamp of the provider.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the creation time
     * when creating test data. In production, the timestamp is automatically set
     * by JPA Auditing when the entity is first saved.
     * 
     * @param createdAt Creation timestamp to set (may be null)
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Sets the last update timestamp of the provider.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the update time
     * when creating test data. In production, the timestamp is automatically
     * updated by JPA Auditing when the entity is modified.
     * 
     * @param updatedAt Last update timestamp to set (may be null)
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
