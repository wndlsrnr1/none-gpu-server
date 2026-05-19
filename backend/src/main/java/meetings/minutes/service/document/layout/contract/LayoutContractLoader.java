package meetings.minutes.service.document.layout.contract;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;

/**
 * 문서 레이아웃 계약 로더다.
 */
public final class LayoutContractLoader {

    private static final String DEFAULT_RESOURCE_PATH = "layout/minutes-layout-contract.v1.json";
    private static final LayoutContract DEFAULT_CONTRACT = load(DEFAULT_RESOURCE_PATH);

    private LayoutContractLoader() {
    }

    public static LayoutContract loadDefault() {
        return DEFAULT_CONTRACT;
    }

    static LayoutContract load(String resourcePath) {
        try (InputStream inputStream = new ClassPathResource(resourcePath).getInputStream()) {
            ObjectMapper objectMapper = new ObjectMapper();
            LayoutContract contract = objectMapper.readValue(inputStream, LayoutContract.class);
            LayoutContractValidator.validate(contract);
            return contract;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load layout contract: " + resourcePath, e);
        }
    }
}
