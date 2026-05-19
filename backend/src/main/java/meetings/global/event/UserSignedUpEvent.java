package meetings.global.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 신규 회원 가입 완료 이벤트를 나타내는 클래스 / Event published when a new user completes signup.
 * 
 * <p>
 * 맥락: 사용자가 회원 가입을 성공적으로 마치고 회사가 생성된 직후에 발행됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>신규 가입 사용자 및 생성된 회사 ID 정보 전달</li>
 *   <li>회원 가입 이후의 후속 작업(지갑 생성, 보너스 지급 등) 트리거</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Registration Service -> UserSignedUpEvent -> Post-signup Listeners (Wallet, Mail, etc.)
 *
 * <p>
 * 부작용: 가입 이후의 시스템 초기화 로직(지갑 생성 등)이 비동기 혹은 트랜잭션 종료 후 실행됨
 */
@Getter
public class UserSignedUpEvent extends ApplicationEvent {

    /**
     * ID of the newly created user.
     */
    private final Long userId;

    /**
     * ID of the newly created company.
     */
    private final Long companyId;

    /**
     * Creates a new UserSignedUpEvent.
     * 
     * @param source    Event source (typically the service that published the
     *                  event)
     * @param userId    ID of the newly created user
     * @param companyId ID of the newly created company
     */
    public UserSignedUpEvent(Object source, Long userId, Long companyId) {
        super(source);
        this.userId = userId;
        this.companyId = companyId;
    }
}
