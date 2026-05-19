package meetings.template.validator;

import meetings.accounts.repository.CompanyRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.repository.MinutesTemplateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class TemplateValidatorOrdersTest {

    @Mock
    private MinutesTemplateRepository templateRepository;

    @Mock
    private CompanyRepository companyRepository;

    @InjectMocks
    private TemplateValidator templateValidator;

    @Test
    void prepareOrdersForCreate_trimsAndAcceptsKoreanEnglishNumberAndSpace() {
        List<String> normalized = templateValidator.prepareOrdersForCreate(List.of("  회의 1 ", "Sprint Plan", "Roadmap 2026"));

        assertThat(normalized).containsExactly("회의 1", "Sprint Plan", "Roadmap 2026");
    }

    @Test
    void prepareOrdersForCreate_rejectsSpecialCharacters() {
        assertThatThrownBy(() -> templateValidator.prepareOrdersForCreate(List.of("회의@개요")))
                .isInstanceOf(ClientException.class)
                .satisfies(exception -> {
                    ClientException clientException = (ClientException) exception;
                    assertThat(clientException.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                });
    }

    @Test
    void prepareOrdersForCreate_rejectsBlankAfterTrim() {
        assertThatThrownBy(() -> templateValidator.prepareOrdersForCreate(List.of("   ")))
                .isInstanceOf(ClientException.class)
                .satisfies(exception -> {
                    ClientException clientException = (ClientException) exception;
                    assertThat(clientException.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                });
    }

    @Test
    void prepareOrdersForPatch_returnsNullWhenInputIsMissingOrEmpty() {
        List<String> whenNull = templateValidator.prepareOrdersForPatch(null);
        List<String> whenEmpty = templateValidator.prepareOrdersForPatch(List.of());

        assertThat(whenNull).isNull();
        assertThat(whenEmpty).isNull();
    }

    @Test
    void prepareOrdersForPatch_trimsAndValidatesWithSamePolicyAsCreate() {
        List<String> normalized = templateValidator.prepareOrdersForPatch(List.of("  개발 회의  ", "Weekly Review 2"));

        assertThat(normalized).containsExactly("개발 회의", "Weekly Review 2");
    }
}
