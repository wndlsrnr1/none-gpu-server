# Meeting Flow Backend

Spring Boot 기반 회의록 자동화 API 서버입니다. 인증, 회의 세션, STT 연동, AI 회의록 생성, 문서 생성, 크레딧/주문, 관리자 API를 담당합니다.

## 기술 스택

- Java 17
- Spring Boot 3
- Gradle
- JPA/Hibernate
- Flyway
- MySQL
- Redis

## 실행 모드

- `APP_MODE=api`: REST API와 WebSocket 요청 처리
- `APP_MODE=worker`: STT/AI 회의록 비동기 작업 처리
- `APP_MODE=scheduler`: 주기 작업 처리
- `APP_MODE=migrate`: 마이그레이션 실행

## 환경 변수

`backend/.env.example`을 참고해 실제 값은 저장소 밖에서 주입합니다.

## 검증

```bash
./gradlew test
```
