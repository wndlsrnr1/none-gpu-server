package meetings.common.document;

import meetings.minutes.controller.model.MinutesResponse;
import meetings.minutes.controller.model.MinutesUpdateRequest;
import meetings.minutes.entity.Minutes;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesUpdateRequestDto;
import meetings.template.controller.model.TemplateCreateRequest;
import meetings.template.controller.model.TemplateResponse;
import meetings.template.controller.model.TemplateUpdateRequest;
import meetings.template.entity.MinutesTemplate;
import meetings.template.service.model.TemplateCreateRequestDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentDisplayContractTest {

    @Test
    @DisplayName("문서 표시 계약은 중앙 문구와 구분선 스타일만 공개한다")
    void documentDisplayContract_ExposesOnlyCenterTextAndSeparatorStyle() {
        Class<?>[] contractTypes = {
                MinutesTemplate.class,
                TemplateCreateRequest.class,
                TemplateUpdateRequest.class,
                TemplateResponse.class,
                TemplateCreateRequestDto.class,
                TemplateUpdateRequestDto.class,
                TemplateDto.class,
                Minutes.class,
                MinutesUpdateRequest.class,
                MinutesUpdateRequestDto.class,
                MinutesResponse.class,
                MinutesResultDto.class,
                MinutesViewSnapshot.class
        };

        for (Class<?> contractType : contractTypes) {
            Set<String> fieldNames = Arrays.stream(contractType.getDeclaredFields())
                    .map(Field::getName)
                    .collect(Collectors.toSet());

            assertThat(fieldNames)
                    .as("%s must not expose editable left/right header text", contractType.getSimpleName())
                    .doesNotContain("companyHeaderLeftText", "companyHeaderRightText");
            assertThat(fieldNames)
                    .as("%s must expose center header text and separator style", contractType.getSimpleName())
                    .contains("companyHeaderCenterText", "documentSeparatorStyle");
        }
    }

    @Test
    @DisplayName("문서 구분선 스타일은 시안의 8개 프리셋을 모두 지원한다")
    void documentSeparatorStyle_SupportsAllDesignPresets() {
        assertThat(Arrays.stream(DocumentSeparatorStyle.values()).map(Enum::name))
                .containsExactlyInAnyOrder(
                        "SOLID",
                        "DOTTED",
                        "SQUARE_DOTTED",
                        "SHORT_DASHED",
                        "DASHED",
                        "LONG_DASHED",
                        "DASH_DOT",
                        "DASH_DOT_DOT");
    }
}
