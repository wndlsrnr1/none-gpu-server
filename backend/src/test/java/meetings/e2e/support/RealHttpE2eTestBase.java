package meetings.e2e.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class RealHttpE2eTestBase {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate testRestTemplate;

    protected final int getPort() {
        return port;
    }

    protected final ResponseEntity<String> getForString(String path) {
        return testRestTemplate.getForEntity(buildUrl(path), String.class);
    }

    protected final String buildUrl(String path) {
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        return "http://localhost:" + port + normalizedPath;
    }
}
