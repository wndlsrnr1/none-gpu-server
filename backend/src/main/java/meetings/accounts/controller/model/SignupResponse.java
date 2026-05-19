package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.UserDto;

/**
 * Controller DTO for signup completion response.
 * 
 * <p>
 * This DTO contains response data returned to the client after signup completion.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignupResponse {
    
    @Schema(description = "사용자 ID / User ID", example = "1")
    private Long id;
    
    @Schema(description = "이메일 주소 / Email address", example = "user@example.com")
    private String email;
    
    @Schema(description = "사용자 이름 / Username", example = "John Doe")
    private String username;
    
    @Schema(description = "사용자 타입 / User type", example = "USER")
    private String type;
    
    /**
     * Creates a SignupResponse from a Service DTO.
     * 
     * @param userDto UserDto (must not be null)
     * @return Created SignupResponse
     */
    public static SignupResponse of(UserDto userDto) {
        return SignupResponse.builder()
                .id(userDto.getId())
                .email(userDto.getEmail())
                .username(userDto.getUsername())
                .type(userDto.getType().name())
                .build();
    }
}

