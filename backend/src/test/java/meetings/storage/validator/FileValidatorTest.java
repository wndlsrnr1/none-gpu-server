package meetings.storage.validator;

import meetings.storage.config.StorageConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

@DisplayName("File Validator Tests")
class FileValidatorTest {

    @Test
    @DisplayName("validateFileExtension: Should allow HWP documents by default storage policy")
    void validateFileExtension_allowsHwpDocumentByDefaultPolicy() {
        FileValidator fileValidator = new FileValidator(new StorageConfig().storagePolicyConfig());

        assertThatCode(() -> fileValidator.validateFileExtension("minutes-session-11.hwp", null))
                .doesNotThrowAnyException();
    }
}
