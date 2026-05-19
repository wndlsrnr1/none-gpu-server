package meetings.e2e.bootstrap;

import meetings.e2e.support.RealHttpE2eTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class RealHttpBootstrapTest extends RealHttpE2eTestBase {

    @Test
    @DisplayName("Bootstrap starts on random port and serves real HTTP responses")
    void shouldBootRandomPortAndServeRealHttpResponse() {
        ResponseEntity<String> response = getForString("/__e2e_bootstrap_missing_mapping");

        assertThat(getPort()).isPositive();
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getHeaders().containsKey("Content-Type")).isTrue();
    }
}
