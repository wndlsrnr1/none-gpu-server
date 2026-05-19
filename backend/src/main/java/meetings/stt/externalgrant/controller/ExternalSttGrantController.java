package meetings.stt.externalgrant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.RestResponse;
import meetings.stt.externalgrant.ExternalSttGrantIntrospectionDto;
import meetings.stt.externalgrant.ExternalSttGrantIssueDto;
import meetings.stt.externalgrant.ExternalSttGrantService;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIntrospectionRequest;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIntrospectionResponse;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIssueRequest;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIssueResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 외부 STT grant 발급과 introspection HTTP endpoint를 제공하는 컨트롤러.
 *
 * <p>호출자/맥락: frontend는 realtime grant 발급 endpoint를 호출하고, 외부 STT 서버는 introspection endpoint를
 * 호출한다.
 *
 * <p>책임/계약:
 * <ul>
 *   <li>HTTP request DTO 검증</li>
 *   <li>인증 객체에서 사용자 ID 추출</li>
 *   <li>grant 관련 판단을 서비스 계층에 위임</li>
 * </ul>
 *
 * <p>데이터 흐름: HTTP 요청 -> request DTO -> {@link ExternalSttGrantService} -> response DTO.
 *
 * <p>부작용: 없음. DB 조회와 token 발급 판단은 서비스 계층에서 수행한다.
 *
 * <p>스레드 안전성: singleton controller이지만 final service 참조와 요청 단위 값만 사용한다.
 *
 * <p>예외: 인증 claim 누락은 {@link IllegalArgumentException}, service 검증 실패는
 * {@code ClientException}으로 전파된다.
 *
 * <p>반환값: 각 endpoint는 {@code RestResponse}로 감싼 response DTO를 반환한다.
 *
 * <p>설명: 컨트롤러는 라우팅과 DTO 변환만 맡는다. 세션 권한 판단은 서비스가 처리한다. endpoint 경로는 외부
 * 계약이므로 패키지명과 무관하게 유지된다.
 */
@RestController
@RequestMapping("/api/v1/stt/external-grants")
@RequiredArgsConstructor
public class ExternalSttGrantController {

    private static final String STT_INTEGRATION_SECRET_HEADER = "X-External-Stt-Secret";

    private final ExternalSttGrantService externalSttGrantService;

    /**
     * realtime STT 연결에 사용할 외부 grant를 발급한다.
     *
     * <p>호출자/맥락: 로그인한 사용자가 realtime STT 연결 또는 재연결 전에 호출한다.
     *
     * <p>책임/계약: 인증된 사용자만 호출할 수 있으며 sessionId 검증과 권한 판단은 service에 위임한다.
     *
     * <p>데이터 흐름: Authorization bearer token -> Authentication -> userId -> request.sessionId -> service.
     *
     * <p>부작용: 없음. 세션 접근 권한 검증과 token 발급은 서비스 계층으로 위임한다.
     *
     * <p>스레드 안전성: 요청 DTO와 인증 객체에서 지역 값만 추출해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 인증 객체에 user_id claim이 없으면 {@link IllegalArgumentException}이 발생한다. 서비스 권한
     * 검증 실패는 {@code ClientException}으로 전파된다.
     *
     * <p>반환값: externalSttToken, expiresAt, renewAfter를 담은 공통 REST 응답. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: request에는 sessionId만 들어온다. userId는 access token에서 꺼낸다. refresh token은 외부 STT
     * 서버로 전달하지 않는다.
     *
     * @param request realtime grant 발급 요청 DTO. null이면 안 되며 sessionId가 필요하다.
     * @param authentication Spring Security 인증 객체. details에 user_id claim이 있어야 한다.
     * @return externalSttToken, expiresAt, renewAfter를 담은 공통 REST 응답. 정상 응답에서는 null이 아니다.
     * @throws IllegalArgumentException 인증 객체에서 user_id claim을 찾을 수 없을 때
     * @throws meetings.common.exception.ClientException 세션이 없거나, 활성 멤버십이 없거나, 세션 회사가 다를 때
     */
    @PostMapping("/realtime")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RestResponse<ExternalSttGrantIssueResponse>> issueRealtimeGrant(
            @Valid @RequestBody ExternalSttGrantIssueRequest request,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        ExternalSttGrantIssueDto grant = externalSttGrantService.issueRealtimeGrant(userId, request.getSessionId());
        return ResponseEntity.ok(RestResponse.success(ExternalSttGrantIssueResponse.of(grant)));
    }

    /**
     * 외부 STT 서버가 보낸 grant token의 활성 상태를 확인한다.
     *
     * <p>호출자/맥락: realtime 또는 async STT 외부 서버가 backend에 token 검증을 위임할 때 호출한다.
     *
     * <p>책임/계약: header secret과 body token만 받아 service의 introspection 계약으로 위임한다.
     *
     * <p>데이터 흐름: {@code X-External-Stt-Secret} header와 request.token -> service introspection -> response DTO.
     *
     * <p>부작용: 없음. token 상태 저장이나 revoke 처리는 v1에서 수행하지 않는다.
     *
     * <p>스레드 안전성: 요청 header와 DTO에서 지역 값만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: integration secret이 없거나 일치하지 않으면 서비스에서 ClientException이 발생한다.
     *
     * <p>반환값: active 여부와 최소 grant 정보를 담은 공통 REST 응답. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: header secret은 외부 서버인지 확인하는 열쇠다. token이 유효하면 active=true와 최소 claim을
     * 돌려준다. token이 틀리면 active=false가 된다.
     *
     * @param integrationSecret 외부 STT 서버 인증 header 값. null이면 서비스에서 인증 실패로 판단한다.
     * @param request introspection 요청 DTO. null이면 안 되며 token이 필요하다.
     * @return active 여부와 최소 grant 정보를 담은 공통 REST 응답. 정상 응답에서는 null이 아니다.
     * @throws meetings.common.exception.ClientException integration secret이 없거나 일치하지 않을 때
     */
    @PostMapping("/introspect")
    public ResponseEntity<RestResponse<ExternalSttGrantIntrospectionResponse>> introspect(
            @RequestHeader(value = STT_INTEGRATION_SECRET_HEADER, required = false) String integrationSecret,
            @Valid @RequestBody ExternalSttGrantIntrospectionRequest request) {
        ExternalSttGrantIntrospectionDto result = externalSttGrantService.introspect(
                integrationSecret,
                request.getToken());
        return ResponseEntity.ok(RestResponse.success(ExternalSttGrantIntrospectionResponse.of(result)));
    }
}
