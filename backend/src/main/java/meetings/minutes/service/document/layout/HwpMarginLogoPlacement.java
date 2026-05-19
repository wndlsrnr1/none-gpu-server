package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.layout.contract.LayoutContract;

import java.util.Objects;

/**
 * HWP 머리말/꼬리말 컨테이너 내부 좌표계로 변환한 로고 배치 값이다.
 */
public record HwpMarginLogoPlacement(boolean top, double xMm, double yMm) {

    public static HwpMarginLogoPlacement resolve(
            LayoutContract contract,
            String rawPosition,
            double logoWidthMm,
            double logoHeightMm
    ) {
        Objects.requireNonNull(contract, "contract must not be null");

        String normalized = normalize(contract, rawPosition);
        boolean top = normalized.startsWith("top");
        String horizontal = normalized.substring(normalized.indexOf('-') + 1);

        double xMm = resolveX(contract, horizontal, logoWidthMm);
        double yMm = resolveY(contract, top, logoHeightMm);
        return new HwpMarginLogoPlacement(top, xMm, yMm);
    }

    private static String normalize(LayoutContract contract, String rawPosition) {
        String normalized = Objects.toString(rawPosition, "top-left")
                .trim()
                .toLowerCase()
                .replace("_", "-");
        if (contract.logo().allowedPositions().contains(normalized)) {
            return normalized;
        }
        return "top-left";
    }

    private static double resolveX(LayoutContract contract, String horizontal, double logoWidthMm) {
        double contentWidthMm = contract.page().widthMm()
                - contract.page().margin().leftMm()
                - contract.page().margin().rightMm();
        return switch (horizontal) {
            case "center" -> (contentWidthMm - logoWidthMm) / 2.0d;
            case "right" -> contentWidthMm - logoWidthMm;
            default -> 0.0d;
        };
    }

    private static double resolveY(LayoutContract contract, boolean top, double logoHeightMm) {
        double marginHeightMm = top
                ? contract.page().margin().topMm()
                : contract.page().margin().bottomMm();
        double marginLocalCenterY = Math.max(0.0d, (marginHeightMm - logoHeightMm) / 2.0d);
        if (top) {
            return marginLocalCenterY - contract.page().margin().topMm();
        }
        return marginLocalCenterY;
    }
}
