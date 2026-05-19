package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.FindIdRequestDto;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "아이디 찾기 요청 / Find ID request")
public class FindIdRequest {

    @Schema(description = "가입 이메일 / Registered email", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @Schema(description = "가입 휴대폰 번호 / Registered phone number", example = "010-1234-5678", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Phone number is required")
    @Size(max = 20)
    private String phoneNumber;

    public FindIdRequestDto toDto() {
        return FindIdRequestDto.builder()
                .email(email)
                .phoneNumber(phoneNumber)
                .build();
    }
}
