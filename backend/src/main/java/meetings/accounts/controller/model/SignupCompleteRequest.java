package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.SignupCompleteRequestDto;

/**
 * Controller DTO for signup completion.
 * 
 * <p>
 * This DTO is used when receiving signup completion requests from clients.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignupCompleteRequest {
    
    @Schema(description = "이메일 주소 / Email address", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required.")
    @Email(message = "Invalid email format.")
    private String email;
    
    @Schema(description = "비밀번호 (최소 8자) / Password (minimum 8 characters)", example = "password123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Password is required.")
    @Size(min = 8, message = "Password must be at least 8 characters.")
    private String password;
    
    @Schema(description = "사용자 이름 (최대 150자) / User name (maximum 150 characters)", example = "John Doe", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Name is required.")
    @Size(max = 150, message = "Name can be up to 150 characters.")
    private String name;
    
    @Schema(description = "이용약관 동의 여부 / Terms of service agreement", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Terms of service agreement is required.")
    private Boolean termsOfService;
    
    @Schema(description = "개인정보 처리방침 동의 여부 / Privacy policy agreement", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Privacy policy agreement is required.")
    private Boolean privacyPolicy;
    
    @Schema(description = "만 14세 이상 동의 여부 / Age 14 or older agreement", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Age 14 or older agreement is required.")
    private Boolean over14;
    
    @Schema(description = "마케팅 수신 동의 여부 (기본값: false) / Marketing consent (default: false)", example = "false")
    @Builder.Default
    private Boolean marketingOptIn = false;
    
    /**
     * Converts Controller DTO to Service DTO.
     * 
     * @return Converted SignupCompleteRequestDto
     */
    public SignupCompleteRequestDto toDto() {
        return SignupCompleteRequestDto.builder()
                .email(email)
                .password(password)
                .name(name)
                .termsOfService(termsOfService)
                .privacyPolicy(privacyPolicy)
                .over14(over14)
                .marketingOptIn(marketingOptIn != null ? marketingOptIn : false)
                .build();
    }
}

