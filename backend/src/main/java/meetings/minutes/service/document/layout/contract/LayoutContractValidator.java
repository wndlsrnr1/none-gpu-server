package meetings.minutes.service.document.layout.contract;

import java.util.Set;

/**
 * 문서 레이아웃 계약 유효성 검증기다.
 */
public final class LayoutContractValidator {

    private static final Set<String> REQUIRED_LOGO_POSITIONS = Set.of(
            "top-left",
            "top-center",
            "top-right",
            "bottom-left",
            "bottom-center",
            "bottom-right"
    );

    private LayoutContractValidator() {
    }

    public static void validate(LayoutContract contract) {
        if (contract == null) {
            throw new IllegalArgumentException("Layout contract is required");
        }
        if (!"v1".equals(contract.version())) {
            throw new IllegalArgumentException("Unsupported layout contract version: " + contract.version());
        }
        if (contract.page() == null || contract.page().margin() == null) {
            throw new IllegalArgumentException("Page and margin are required");
        }
        if (contract.pagination() == null) {
            throw new IllegalArgumentException("Pagination is required");
        }
        if (contract.typography() == null) {
            throw new IllegalArgumentException("Typography is required");
        }
        if (contract.logo() == null || contract.logo().allowedPositions() == null) {
            throw new IllegalArgumentException("Logo configuration is required");
        }

        requirePositive(contract.page().widthMm(), "page.widthMm");
        requirePositive(contract.page().heightMm(), "page.heightMm");
        requirePositive(contract.page().gapMm(), "page.gapMm");
        requirePositive(contract.page().margin().leftMm(), "page.margin.leftMm");
        requirePositive(contract.page().margin().rightMm(), "page.margin.rightMm");
        requirePositive(contract.page().margin().topMm(), "page.margin.topMm");
        requirePositive(contract.page().margin().bottomMm(), "page.margin.bottomMm");
        if (contract.page().margin().leftMm() != contract.page().margin().rightMm()) {
            throw new IllegalArgumentException("Left/right margin must be equal for current renderers");
        }

        int contentHeight = contract.page().heightMm()
                - contract.page().margin().topMm()
                - contract.page().margin().bottomMm();
        if (contentHeight <= 0) {
            throw new IllegalArgumentException("Computed content height must be positive");
        }

        requirePositive(contract.pagination().firstPageMetaReservedMm(), "pagination.firstPageMetaReservedMm");
        requireNonNegative(contract.pagination().lastPageFooterReservedMm(), "pagination.lastPageFooterReservedMm");
        requirePositive(contract.pagination().sectionChunkCharLimit(), "pagination.sectionChunkCharLimit");

        requirePositive(contract.typography().titlePx(), "typography.titlePx");
        requirePositive(contract.typography().authorPx(), "typography.authorPx");
        if (contract.typography().titlePx() <= contract.typography().authorPx()) {
            throw new IllegalArgumentException("Title size must be larger than author size");
        }

        requirePositive(contract.logo().widthMm(), "logo.widthMm");
        requirePositive(contract.logo().heightMm(), "logo.heightMm");
        Set<String> providedPositions = Set.copyOf(contract.logo().allowedPositions());
        if (!providedPositions.equals(REQUIRED_LOGO_POSITIONS)) {
            throw new IllegalArgumentException("Logo positions must match the required six anchors");
        }
    }

    private static void requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0");
        }
    }

    private static void requireNonNegative(int value, String fieldName) {
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than or equal to 0");
        }
    }
}
