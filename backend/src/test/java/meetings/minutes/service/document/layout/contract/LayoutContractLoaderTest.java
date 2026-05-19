package meetings.minutes.service.document.layout.contract;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LayoutContractLoaderTest {

    @Test
    @DisplayName("기본 레이아웃 계약을 classpath에서 로드한다")
    void loadDefault_loadsClasspathContract() {
        LayoutContract contract = LayoutContractLoader.loadDefault();

        assertThat(contract.version()).isEqualTo("v1");
        assertThat(contract.page().margin().leftMm()).isEqualTo(22);
        assertThat(contract.page().margin().rightMm()).isEqualTo(22);
        assertThat(contract.page().margin().topMm()).isEqualTo(28);
        assertThat(contract.page().margin().bottomMm()).isEqualTo(28);
        assertThat(contract.typography().titlePx()).isEqualTo(21);
        assertThat(contract.typography().authorPx()).isEqualTo(14);
        assertThat(contract.logo().allowedPositions()).containsExactlyInAnyOrder(
                "top-left", "top-center", "top-right", "bottom-left", "bottom-center", "bottom-right"
        );
    }

    @Test
    @DisplayName("지원하지 않는 버전이면 검증에서 실패한다")
    void validate_throwsWhenVersionIsInvalid() {
        LayoutContract invalid = new LayoutContract(
                "v0",
                new LayoutContract.Page(210, 297, 8, new LayoutContract.Margin(22, 22, 28, 28)),
                new LayoutContract.Pagination(66, 26, 360),
                new LayoutContract.Typography(21, 14),
                new LayoutContract.Logo(35, 12, List.of(
                        "top-left", "top-center", "top-right", "bottom-left", "bottom-center", "bottom-right"
                ))
        );

        assertThatThrownBy(() -> LayoutContractValidator.validate(invalid))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported layout contract version");
    }

    @Test
    @DisplayName("로고 앵커 6개가 아니면 검증에서 실패한다")
    void validate_throwsWhenLogoAnchorsAreIncomplete() {
        LayoutContract invalid = new LayoutContract(
                "v1",
                new LayoutContract.Page(210, 297, 8, new LayoutContract.Margin(22, 22, 28, 28)),
                new LayoutContract.Pagination(66, 26, 360),
                new LayoutContract.Typography(21, 14),
                new LayoutContract.Logo(35, 12, List.of("top-left", "top-right"))
        );

        assertThatThrownBy(() -> LayoutContractValidator.validate(invalid))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Logo positions must match");
    }
}
