package meetings.accounts.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateCompatibilityTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "verification-email.html",
            "password-reset-email.html",
            "minutes-completion-email.html",
            "minutes-failure-email.html",
            "minutes-documents-email.html"
    })
    @DisplayName("Email templates should be table based and not depend on style tag")
    void templates_areTableBased_withoutStyleTag(String templateFile) throws IOException {
        String html = readTemplate(templateFile);

        assertThat(html)
                .doesNotContain("<style")
                .contains("<table")
                .contains("style=\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "minutes-completion-email.html",
            "minutes-failure-email.html",
            "minutes-documents-email.html",
            "password-reset-email.html"
    })
    @DisplayName("Templates with dynamic long text fields should preserve line wrapping safety")
    void templates_haveLineWrapSafety(String templateFile) throws IOException {
        String html = readTemplate(templateFile);

        assertThat(html)
                .contains("word-break")
                .contains("overflow-wrap");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "verification-email.html",
            "password-reset-email.html"
    })
    @DisplayName("Account templates should preserve key bindings and CTA semantics")
    void accountTemplates_preserveBindings(String templateFile) throws IOException {
        String html = readTemplate(templateFile);

        assertThat(html).contains("accountContentShell");

        if ("verification-email.html".equals(templateFile)) {
            assertThat(html)
                    .contains("th:text=\"${code}\"")
                    .contains("letter-spacing:12px")
                    .contains("color:#2b7fff");
            return;
        }

        assertThat(html)
                .contains("th:href=\"${resetUrl}\"")
                .contains("background-color:#2b7fff")
                .contains("word-break:break-all");
    }

    private String readTemplate(String templateFile) throws IOException {
        ClassPathResource resource = new ClassPathResource("templates/email/" + templateFile);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}
