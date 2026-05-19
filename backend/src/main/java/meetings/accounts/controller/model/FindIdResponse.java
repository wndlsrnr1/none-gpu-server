package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.FindIdResultDto;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "아이디 찾기 응답 / Find ID response")
public class FindIdResponse {

    @Schema(description = "마스킹된 로그인 이메일 / Masked login email", example = "t****r@example.com")
    private String maskedEmail;

    public static FindIdResponse of(FindIdResultDto dto) {
        return FindIdResponse.builder()
                .maskedEmail(dto.getMaskedEmail())
                .build();
    }
}
