package meetings.minutes.controller.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 회의록 문서 이메일 발송 요청 DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesDocumentEmailSendRequest {

    @NotEmpty(message = "recipients is required")
    private List<@NotBlank(message = "recipient email is required") @Email(message = "recipient email must be valid") String> recipients;
}
