package meetings.session.service.model;

import meetings.storage.service.model.FileDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 오디오 파일 업로드 결과를 담는 서비스 계층의 DTO.
 *
 * <p>
 * 맥락: 서비스 계층에서 오디오 파일 업로드 로직이 완료된 후, 업데이트된 세션 정보와 생성된 파일 정보를 함께 반환할 때 사용.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 데이터(SessionDto)와 파일 데이터(FileDto)를 하나의 객체로 캡슐화</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> AudioUploadResultDto -> Controller
 *
 * <p>
 * 부작용: 없음
 *
 * Service DTO containing audio upload result information.
 * 
 * <p>
 * This DTO is used in the service layer when returning audio upload results.
 * Contains session information and file information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioUploadResultDto {

    /** Session information. */
    private SessionDto session;

    /** File information. */
    private FileDto file;
}
