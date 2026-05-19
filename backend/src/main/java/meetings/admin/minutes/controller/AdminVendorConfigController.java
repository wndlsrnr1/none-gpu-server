package meetings.admin.minutes.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.admin.minutes.controller.model.VendorConfigCreateRequest;
import meetings.admin.minutes.controller.model.VendorConfigResponse;
import meetings.admin.minutes.controller.model.VendorConfigUpdateRequest;
import meetings.admin.minutes.service.AdminVendorConfigService;
import meetings.admin.minutes.service.model.VendorConfigDto;
import meetings.common.controller.RestResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 벤더 설정 관리 컨트롤러
 *
 * <p>
 * 맥락: 관리자 페이지(백오피스)에서 시스템의 STT/AI 벤더 설정을 관리하기 위해 호출됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 설정 목록 조회 및 상세 정보 제공</li>
 *   <li>신규 벤더 설정 등록 및 기존 설정 수정/삭제</li>
 *   <li>특정 벤더 설정을 시스템의 활성 설정으로 지정</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 관리자 요청(HTTP) -> Controller -> AdminVendorConfigService -> DB 반영 및 결과 반환
 *
 * <p>
 * 부작용: 활성 설정 변경 시 기존의 다른 활성 설정이 비활성화됨
 */
@RestController
@RequestMapping("/api/v1/admin/minutes/vendors")
@RequiredArgsConstructor
@Tag(name = "admin/minutes/vendors", description = "Admin Vendor Config Management API")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVendorConfigController {

    private final AdminVendorConfigService adminVendorConfigService;

    @GetMapping
    @Operation(summary = "벤더 설정 목록 조회 (관리자) / List vendor configs (admin)", description = "등록된 모든 벤더 설정 목록을 조회합니다. / Retrieves a list of all registered vendor configurations.")
    public ResponseEntity<RestResponse<List<VendorConfigResponse>>> listConfigs() {
        List<VendorConfigResponse> response = adminVendorConfigService.findAll().stream()
                .map(VendorConfigResponse::of)
                .collect(Collectors.toList());

        return ResponseEntity.ok(RestResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "벤더 설정 생성 (관리자) / Create vendor config (admin)", description = "새로운 벤더 설정을 생성합니다. isActive가 true이면 기존 활성 설정은 비활성화됩니다. / Creates a new vendor configuration. If isActive is true, the existing active configuration will be deactivated.")
    public ResponseEntity<RestResponse<VendorConfigResponse>> createConfig(
            @Valid @RequestBody VendorConfigCreateRequest request) {
        VendorConfigDto configDto = adminVendorConfigService.create(request.toDto());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(VendorConfigResponse.of(configDto)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "벤더 설정 수정 (관리자) / Update vendor config (admin)", description = "기존 벤더 설정을 수정합니다. / Updates an existing vendor configuration.")
    public ResponseEntity<RestResponse<VendorConfigResponse>> updateConfig(
            @Parameter(description = "설정 ID", required = true) @PathVariable Long id,
            @RequestBody VendorConfigUpdateRequest request) {
        VendorConfigDto configDto = adminVendorConfigService.update(id, request.toDto());
        return ResponseEntity.ok(RestResponse.success(VendorConfigResponse.of(configDto)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "벤더 설정 삭제 (관리자) / Delete vendor config (admin)", description = "벤더 설정을 삭제합니다. / Deletes a vendor configuration.")
    public ResponseEntity<RestResponse<Void>> deleteConfig(
            @Parameter(description = "설정 ID", required = true) @PathVariable Long id) {
        adminVendorConfigService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(RestResponse.success());
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "벤더 설정 활성화 (관리자) / Activate vendor config (admin)", description = "특정 벤더 설정을 활성화합니다. 다른 모든 설정은 비활성화됩니다. / Activates a specific vendor configuration. All other configurations will be deactivated.")
    public ResponseEntity<RestResponse<Void>> activateConfig(
            @Parameter(description = "활성화할 설정 ID", required = true) @PathVariable Long id) {
        adminVendorConfigService.activate(id);
        return ResponseEntity.ok(RestResponse.success());
    }
}
