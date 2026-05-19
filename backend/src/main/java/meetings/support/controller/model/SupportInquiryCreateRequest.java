package meetings.support.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.support.service.model.SupportInquiryCreateRequestDto;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SupportInquiryCreateRequest {

    @NotBlank
    @Size(max = 120)
    private String title;

    @NotBlank
    @Size(max = 5000)
    private String content;

    public SupportInquiryCreateRequestDto toDto() {
        return new SupportInquiryCreateRequestDto(title, content);
    }
}
