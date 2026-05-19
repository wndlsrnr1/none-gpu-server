package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing STT provider configuration.
 * 
 * <p>
 * This DTO is used to transfer provider configuration data between Service and Client layers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttProviderDto {

    /**
     * API endpoint URL.
     */
    private String url;

    /**
     * API authentication secret key.
     */
    private String secretKey;
}
