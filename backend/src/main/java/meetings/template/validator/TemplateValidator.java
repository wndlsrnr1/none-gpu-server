package meetings.template.validator;

import meetings.accounts.repository.CompanyRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.repository.MinutesTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Validator component for template-related business rules.
 * 
 * <p>
 * This class validates template-related business rules.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>Template name uniqueness check (within company/department scope)</li>
 * <li>Company existence check</li>
 * <li>Template ownership validation (company ownership)</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class TemplateValidator {

    private static final Pattern ALLOWED_ORDER_ITEM_PATTERN = Pattern.compile("^[가-힣A-Za-z0-9 ]+$");

    private final MinutesTemplateRepository templateRepository;
    private final CompanyRepository companyRepository;

    /**
     * Validates that the template name is unique within the company/department
     * scope.
     * 
     * <p>
     * This method checks if a template with the same name already exists:
     * <ul>
     * <li>If departmentId is provided: checks uniqueness within the department</li>
     * <li>If departmentId is null: checks uniqueness within the company
     * (company-wide templates)</li>
     * </ul>
     * 
     * @param companyId    Company ID (must not be null)
     * @param departmentId Department ID (may be null for company-wide templates)
     * @param name         Template name to check (must not be null)
     * @throws ClientException if a template with the same name already exists in
     *                         the scope
     */
    public void validateTemplateNameUnique(Long companyId, Long departmentId, String name) {
        boolean exists;
        if (departmentId != null) {
            exists = templateRepository.existsByCompanyIdAndDepartmentIdAndName(companyId, departmentId, name);
        } else {
            exists = templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, name);
        }

        if (exists) {
            String scope = departmentId != null ? "department" : "company";
            throw new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE,
                    "Template name already exists in the %s scope. companyId=%s, departmentId=%s, name=%s"
                            .formatted(scope, companyId, departmentId, name));
        }
    }

    /**
     * Validates that the company exists.
     * 
     * <p>
     * This method checks if the company with the given ID exists.
     * 
     * @param companyId Company ID to check (must not be null)
     * @throws ClientException if the company does not exist
     */
    public void validateCompanyExists(Long companyId) {
        if (!companyRepository.existsById(companyId)) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Company not found. companyId=%s".formatted(companyId));
        }
    }

    /**
     * Validates that a template belongs to the specified company.
     * 
     * <p>
     * This method checks if a template with the given ID exists and belongs to
     * the specified company.
     * If the template does not exist or belongs to a different company, a
     * ClientException is thrown.
     * 
     * @param templateId Template ID to check (must not be null)
     * @param companyId  Company ID to validate ownership against (must not be null)
     * @throws ClientException if the template does not exist or belongs to a
     *                         different
     *                         company
     */
    public void validateTemplateOwnership(Long templateId, Long companyId) {
        boolean exists = templateRepository.findByIdAndCompanyId(templateId, companyId).isPresent();
        if (!exists) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Template not found or does not belong to the company. templateId=%s, companyId=%s"
                            .formatted(templateId, companyId));
        }
    }

    /**
     * Validates that the template name is unique within the company/department
     * scope, excluding the current template.
     * 
     * <p>
     * This method is used when updating a template to check if the new name
     * conflicts with existing templates. The current template is excluded from
     * the check, allowing the template to keep its current name.
     * 
     * <p>
     * This method checks if a template with the same name already exists:
     * <ul>
     * <li>If departmentId is provided: checks uniqueness within the department</li>
     * <li>If departmentId is null: checks uniqueness within the company
     * (company-wide templates)</li>
     * </ul>
     * 
     * @param companyId       Company ID (must not be null)
     * @param departmentId    Department ID (may be null for company-wide templates)
     * @param name            Template name to check (must not be null)
     * @param excludeTemplateId Template ID to exclude from the check (must not be null)
     * @throws ClientException if a template with the same name already exists in
     *                         the scope (excluding the specified template ID)
     */
    public void validateTemplateNameUniqueForUpdate(Long companyId, Long departmentId, String name, Long excludeTemplateId) {
        boolean exists;
        if (departmentId != null) {
            exists = templateRepository.existsByCompanyIdAndDepartmentIdAndNameAndIdNot(companyId, departmentId, name, excludeTemplateId);
        } else {
            exists = templateRepository.existsByCompanyIdAndDepartmentIsNullAndNameAndIdNot(companyId, name, excludeTemplateId);
        }

        if (exists) {
            String scope = departmentId != null ? "department" : "company";
            throw new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE,
                    "Template name already exists in the %s scope. companyId=%s, departmentId=%s, name=%s"
                            .formatted(scope, companyId, departmentId, name));
        }
    }

    /**
     * 템플릿 생성 요청의 orders 값을 검증 가능한 표준 형태로 준비한다.
     *
     * <p>
     * 호출자/맥락: {@code TemplateServiceImpl#createWithLogoFile}에서 엔티티 생성 직전에 호출된다.
     *
     * <p>
     * 데이터 흐름: 입력 orders -> 빈 값 처리 -> trim/문자 검증 -> 정규화된 리스트 반환.
     *
     * <p>
     * 부작용: 없음. 유효하지 않은 항목이 있으면 {@link ClientException}을 던져 저장을 막는다.
     *
     * <p>
     * 반환값: 생성 엔티티에 바로 저장 가능한 orders 리스트. 입력이 null/빈 배열이면 빈 리스트를 반환한다.
     *
     * <p>
     * 아주 친절한 설명: 생성(create)에서는 orders가 비어 있으면 "초기값 빈 목록"으로 취급한다. 그래서 null을 그대로
     * 저장하지 않고 빈 리스트로 정리한다. 공백이나 허용되지 않은 문자가 들어오면 예외로 조기에 막아 데이터 품질을 지킨다.
     *
     * @param orders 요청으로 전달된 의제/순서 목록 (null 가능)
     * @return 생성 처리용 정규화 목록
     * @throws ClientException 항목이 공백이거나 허용되지 않은 문자를 포함할 때
     */
    public List<String> prepareOrdersForCreate(List<String> orders) {
        if (orders == null || orders.isEmpty()) {
            return new ArrayList<>();
        }
        return normalizeAndValidateOrders(orders);
    }

    /**
     * 템플릿 PATCH 요청의 orders 값을 부분 수정 의미에 맞게 준비한다.
     *
     * <p>
     * 호출자/맥락: {@code TemplateServiceImpl#update}에서 부분 수정 필드 병합 전에 호출된다.
     *
     * <p>
     * 데이터 흐름: 입력 orders -> 미전달/빈값 판정 -> 필요 시 trim/문자 검증 -> 정규화 목록 반환.
     *
     * <p>
     * 부작용: 없음.
     *
     * <p>
     * 반환값: PATCH 병합 규칙용 목록. 입력이 null/빈 배열이면 null을 반환해 기존 orders 값을 유지한다.
     *
     * <p>
     * 아주 친절한 설명: PATCH에서는 null이 "수정하지 않음" 의미이므로 create와 다르게 null을 그대로 유지한다.
     * 그래서 클라이언트가 orders를 보내지 않으면 기존 데이터가 보존된다. 값을 보냈다면 동일한 검증 규칙으로 안전하게 정리한다.
     *
     * @param orders 부분 수정 요청으로 전달된 의제/순서 목록 (null 가능)
     * @return 부분 수정 병합용 목록 또는 null
     * @throws ClientException 항목이 공백이거나 허용되지 않은 문자를 포함할 때
     */
    public List<String> prepareOrdersForPatch(List<String> orders) {
        if (orders == null || orders.isEmpty()) {
            return null;
        }
        return normalizeAndValidateOrders(orders);
    }

    private List<String> normalizeAndValidateOrders(List<String> orders) {
        List<String> normalizedOrders = new ArrayList<>();
        for (String order : orders) {
            String trimmedOrder = order == null ? "" : order.trim();
            if (trimmedOrder.isBlank()) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Order entry cannot be blank after trim.");
            }
            if (!ALLOWED_ORDER_ITEM_PATTERN.matcher(trimmedOrder).matches()) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Order entry contains invalid characters. value=%s".formatted(trimmedOrder));
            }
            normalizedOrders.add(trimmedOrder);
        }
        return normalizedOrders;
    }
}
