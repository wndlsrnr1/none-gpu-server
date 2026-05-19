package meetings.support.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.support.service.model.SupportInquiryAnswerRequestDto;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SupportInquiryAnswerRequest {

    @NotBlank
    @Size(max = 5000)
    private String answer;

    public SupportInquiryAnswerRequestDto toDto() {
        return new SupportInquiryAnswerRequestDto(answer);
    }
}
