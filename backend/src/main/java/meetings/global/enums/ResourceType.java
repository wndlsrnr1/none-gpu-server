package meetings.global.enums;

/**
 * 구매 또는 사용 가능한 리소스 유형을 정의하는 열거형 / Resource type enum defining the types of resources that can be purchased or used.
 *
 * <p>
 * 맥락: 시스템에서 관리하는 유료 리소스(크레딧, 저장공간)의 종류를 구분합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>사용 가능한 리소스 종류 정의</li>
 *   <li>도메인 간 공통 리소스 타입 식별자 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Product/Order -> ResourceType -> Wallet
 *
 * <p>
 * 부작용: 리소스 지급 및 차감 로직의 분기 기준이 됨
 */
public enum ResourceType {
    /** Credit for using AI features (e.g., meeting minutes generation) */
    CREDIT,
    
    /** Storage capacity for file uploads */
    STORAGE_BYTE
}
