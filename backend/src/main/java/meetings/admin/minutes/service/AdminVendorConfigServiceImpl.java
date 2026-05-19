package meetings.admin.minutes.service;

import lombok.RequiredArgsConstructor;
import meetings.admin.minutes.service.model.VendorConfigCreateRequestDto;
import meetings.admin.minutes.service.model.VendorConfigDto;
import meetings.admin.minutes.service.model.VendorConfigUpdateRequestDto;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.VendorConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 벤더 설정 서비스 구현체
 *
 * <p>
 * 맥락: AdminVendorConfigService 인터페이스의 실제 구현체로, 백오피스에서의 벤더 설정 관리 로직을 수행합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 설정의 생성(C), 수정(U), 삭제(D) 및 조회(R) 로직 구현</li>
 *   <li>신규 활성 설정 등록 시 기존 활성 설정들을 일괄 비활성화하여 단일 활성 상태 유지</li>
 *   <li>상세 설정값(API Key, Model Name 등)의 유효한 업데이트 보장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminVendorConfigServiceImpl -> VendorConfigRepository -> DB
 *
 * <p>
 * 부작용: 설정 생성/수정/활성화 시 DB의 여러 레코드 상태가 동시에 변경될 수 있음 (트랜잭션 처리)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminVendorConfigServiceImpl implements AdminVendorConfigService {

    private final VendorConfigRepository vendorConfigRepository;

    @Override
    @Transactional
    public VendorConfigDto create(VendorConfigCreateRequestDto requestDto) {
        if (requestDto.isActive()) {
            deactivateAll();
        }

        VendorConfig config = VendorConfig.builder()
                .vendorName(requestDto.getVendorName())
                .configAlias(requestDto.getConfigAlias())
                .baseUrl(requestDto.getBaseUrl())
                .apiKey(requestDto.getApiKey())
                .adminKey(requestDto.getAdminKey())
                .projectId(requestDto.getProjectId())
                .organizationId(requestDto.getOrganizationId())
                .modelName(requestDto.getModelName())
                .config(requestDto.getConfig())
                .isActive(requestDto.isActive())
                .build();

        return VendorConfigDto.of(vendorConfigRepository.save(config));
    }

    @Override
    @Transactional
    public VendorConfigDto update(Long id, VendorConfigUpdateRequestDto requestDto) {
        VendorConfig config = vendorConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VendorConfig", id));

        if (requestDto.isActive() && !config.isActive()) {
            deactivateAll();
        }

        config.update(
                requestDto.getVendorName(),
                requestDto.getBaseUrl(),
                requestDto.getApiKey(),
                requestDto.getAdminKey(),
                requestDto.getProjectId(),
                requestDto.getOrganizationId(),
                requestDto.getModelName(),
                requestDto.getConfig(),
                requestDto.isActive());

        return VendorConfigDto.of(config);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!vendorConfigRepository.existsById(id)) {
            throw new ResourceNotFoundException("VendorConfig", id);
        }
        vendorConfigRepository.deleteById(id);
    }

    @Override
    public List<VendorConfigDto> findAll() {
        return vendorConfigRepository.findAll().stream()
                .map(VendorConfigDto::of)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void activate(Long id) {
        VendorConfig config = vendorConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VendorConfig", id));

        if (!config.isActive()) {
            deactivateAll();
            config.update(
                    config.getVendorName(),
                    config.getBaseUrl(),
                    config.getApiKey(),
                    config.getAdminKey(),
                    config.getProjectId(),
                    config.getOrganizationId(),
                    config.getModelName(),
                    config.getConfig(),
                    true);
        }
    }

    private void deactivateAll() {
        vendorConfigRepository.findAll().forEach(c -> {
            if (c.isActive()) {
                c.update(
                        c.getVendorName(),
                        c.getBaseUrl(),
                        c.getApiKey(),
                        c.getAdminKey(),
                        c.getProjectId(),
                        c.getOrganizationId(),
                        c.getModelName(),
                        c.getConfig(),
                        false);
            }
        });
    }
}
