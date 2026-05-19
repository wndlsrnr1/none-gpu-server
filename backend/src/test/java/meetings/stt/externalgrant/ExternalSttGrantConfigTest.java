package meetings.stt.externalgrant;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExternalSttGrantConfigTest {

    private static final String VALID_TOKEN_SECRET = "test-external-stt-token-secret-key-32-bytes";
    private static final String VALID_INTROSPECTION_SECRET = "test-introspection-secret";

    @Test
    void dockerProfileRejectsPlaceholderIntrospectionSecret() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("docker");

        assertThatThrownBy(() -> new ExternalSttGrantConfig(
                VALID_TOKEN_SECRET,
                "external-stt-introspection-secret-change-this",
                10L,
                15L,
                environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("EXTERNAL_STT_INTROSPECTION_SECRET");
    }

    @Test
    void dockerProfileRejectsBlankIntrospectionSecret() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("docker");

        assertThatThrownBy(() -> new ExternalSttGrantConfig(
                VALID_TOKEN_SECRET,
                " ",
                10L,
                15L,
                environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("EXTERNAL_STT_INTROSPECTION_SECRET");
    }

    @Test
    void dockerProfileRejectsPlaceholderTokenSecret() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("docker");

        assertThatThrownBy(() -> new ExternalSttGrantConfig(
                "external-stt-token-secret-change-this-in-production-32-bytes",
                VALID_INTROSPECTION_SECRET,
                10L,
                15L,
                environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("EXTERNAL_STT_TOKEN_SECRET");
    }
}
