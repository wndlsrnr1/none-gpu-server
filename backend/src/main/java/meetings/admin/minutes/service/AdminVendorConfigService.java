package meetings.admin.minutes.service;

import meetings.admin.minutes.service.model.VendorConfigCreateRequestDto;
import meetings.admin.minutes.service.model.VendorConfigDto;
import meetings.admin.minutes.service.model.VendorConfigUpdateRequestDto;

import java.util.List;

/**
 * 관리자용 벤더 설정 서비스 인터페이스
 *
 * <p>
 * 맥락: 백오피스 벤더 설정 관리 기능을 처리하는 비즈니스 계층의 인터페이스입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 설정 데이터의 영속성 관리 (CUD)</li>
 *   <li>전체 벤더 설정 목록 조회</li>
 *   <li>설정 활성화 상태 전환 및 독점 활성화 규칙 보장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminVendorConfigService -> Repository -> DB
 *
 * <p>
 * 부작용: DB의 벤더 설정 상태 변경, 활성화 시 타 설정 비활성화 처리
 */
public interface AdminVendorConfigService {
    VendorConfigDto create(VendorConfigCreateRequestDto requestDto);

    VendorConfigDto update(Long id, VendorConfigUpdateRequestDto requestDto);

    void delete(Long id);

    List<VendorConfigDto> findAll();

    void activate(Long id);
}
