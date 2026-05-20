# Meeting Flow 핵심 API

기본적으로 사용되는 Base URL은 다음과 같습니다.

```text
Local Docker: http://localhost:9000/api/v1
Backend direct: http://localhost:8080/api/v1
```

대부분의 API 응답은 아래와 같은 공통 envelope 형식을 사용합니다.

```json
{
  "errorCode": null,
  "errorMessage": null,
  "body": {}
}
```

## 1. 메인 사용자 플로우

### 1-1. 로그인

```http
POST /api/v1/auth/login
```

```json
{
  "email": "user@example.com",
  "password": "password"
}
```

### 1-2. 녹음 세션 시작

```http
POST /api/v1/sessions/recording/start
```

용도: 사용자가 브라우저 화면에서 직접 녹음을 시작할 때 새로운 세션을 생성하거나, 비정상 종료 시 복구 모드로 진입하기 위한 세션을 준비합니다.

### 1-3. 오디오 업로드 및 비동기 회의록 생성 시작

```http
POST /api/v1/minutes/async/upload
Content-Type: multipart/form-data
```

Form data:

```text
audio=<file>
templateId=<template id>
meetingDateTime=2026-05-19T10:00:00
sessionId=<optional>
```

응답:

```json
{
  "errorCode": null,
  "errorMessage": null,
  "body": {
    "jobId": 123,
    "sessionId": 456
  }
}
```

### 1-4. 비동기 작업 상태 조회

```http
GET /api/v1/minutes/async/status/{jobId}
```

상태 예시:

```json
{
  "errorCode": null,
  "errorMessage": null,
  "body": {
    "jobId": 123,
    "status": "RUNNING",
    "sttStatus": "SUCCEEDED",
    "minutesStatus": "RUNNING",
    "minutesId": null,
    "errorMessage": null
  }
}
```

완료 시 응답:

```json
{
  "errorCode": null,
  "errorMessage": null,
  "body": {
    "jobId": 123,
    "status": "SUCCEEDED",
    "minutesId": 789,
    "result": {
      "id": 789,
      "title": "회의록 제목",
      "summary": "회의 요약"
    }
  }
}
```

### 1-5. 회의록 상세 조회

```http
GET /api/v1/minutes/{id}
```

### 1-6. 회의록 수정

```http
PATCH /api/v1/minutes/{id}
```

### 1-7. 회의록 문서 다운로드

```http
GET /api/v1/minutes/{id}/documents?format=PDF
GET /api/v1/minutes/{id}/documents?format=DOCX
GET /api/v1/minutes/{id}/documents?format=HWP
```

### 1-8. 전사 원본 다운로드

```http
GET /api/v1/minutes/{id}/transcript-source
```

### 1-9. 회의록 문서 이메일 발송

```http
POST /api/v1/minutes/{id}/documents/email
```

```json
{
  "recipients": ["recipient@example.com"]
}
```

## 2. STT API

### 2-1. 동기 STT 변환

```http
POST /api/v1/stt/sessions/{sessionId}/convert
```

용도: 특정 세션에 등록된 오디오를 즉각적으로 STT로 변환 요청하고 그 결과를 저장합니다.

### 2-2. STT 결과 조회

```http
GET /api/v1/stt/sessions/{sessionId}
```

### 2-3. 실시간 STT grant 발급

```http
POST /api/v1/stt/external-grants/realtime
```

```json
{
  "sessionId": 123
}
```

용도: 브라우저나 외부 시스템에서 STT 스트리밍을 연결할 때 인증 인가용으로 사용할 짧은 수명의 grant 토큰을 발급합니다.

### 2-4. 외부 STT introspection

```http
POST /api/v1/stt/external-grants/introspect
Header: X-External-Stt-Secret: <integration-secret>
```

```json
{
  "token": "external-stt-token"
}
```

용도: 외부 STT 서버가 클라이언트로부터 전달받은 토큰의 유효성을 백엔드에 직접 확인할 때 호출합니다.

## 3. 세션 / 녹음 / 복구 API

| Method | Endpoint | 설명 |
|---|---|---|
| POST | `/api/v1/sessions/recording/start` | 새로운 녹음 세션 시작 |
| GET | `/api/v1/sessions/recovery` | 진행 중단되어 복구 가능한 세션 목록 조회 |
| POST | `/api/v1/sessions/{sessionId}/recovery/prepare` | 특정 복구 세션 진행 준비 |
| POST | `/api/v1/sessions/audio/upload` | 활성화된 세션에 새로운 오디오 파일 업로드 |
| PUT | `/api/v1/sessions/audio/upload` | 기존 세션에 연결된 오디오 파일 교체 및 덮어쓰기 |
| GET | `/api/v1/sessions/{sessionId}/audio` | 세션에 연결된 오디오 정보 조회 |
| GET | `/api/v1/sessions/{sessionId}/audio/download` | 세션의 원본 오디오 파일 다운로드 |

## 4. 회의록 / 템플릿 API

| Method | Endpoint | 설명 |
|---|---|---|
| POST | `/api/v1/minutes` | 동기 방식으로 즉시 회의록 생성 |
| GET | `/api/v1/minutes` | 회의록 목록 조회 |
| GET | `/api/v1/minutes/{id}` | 특정 회의록 상세 조회 |
| PATCH | `/api/v1/minutes/{id}` | 회의록 내용 수정 |
| PUT | `/api/v1/minutes/{id}/logo` | 회의록 상단의 로고 이미지 업로드 또는 교체 |
| DELETE | `/api/v1/minutes/{id}` | 회의록 삭제 |
| POST | `/api/v1/minutes/async` | 기존에 저장된 세션을 기반으로 비동기 회의록 생성 시작 |
| POST | `/api/v1/minutes/async/upload` | 오디오 업로드와 동시에 비동기 회의록 생성 시작 |
| GET | `/api/v1/minutes/async/status/{jobId}` | 진행 중인 비동기 회의록 생성 작업 상태 조회 |
| POST | `/api/v1/minutes/async/sessions/{sessionId}/recovery` | 중단된 복구 세션을 기반으로 비동기 회의록 생성 재개 |
| GET | `/api/v1/templates` | 사용 가능한 템플릿 목록 조회 |
| POST | `/api/v1/templates` | 새로운 템플릿 생성 |
| GET | `/api/v1/templates/{id}` | 특정 템플릿 상세 정보 조회 |
| PATCH | `/api/v1/templates/{id}` | 템플릿 내용 수정 |
| DELETE | `/api/v1/templates/{id}` | 템플릿 삭제 |
| GET | `/api/v1/template-categories` | 템플릿을 분류하는 카테고리 목록 조회 |

## 5. 결제 / 크레딧 / 지갑 API

| Method | Endpoint | 설명 |
|---|---|---|
| GET | `/api/v1/wallet` | 현재 회사가 보유한 지갑 잔액, 크레딧, 저장공간 현황 조회 |
| GET | `/api/v1/wallet/transactions` | 지갑의 충전 및 차감 거래 내역 조회 |
| POST | `/api/v1/orders` | 결제를 위한 새로운 주문서 생성 |
| POST | `/api/v1/payments` | 생성된 주문에 대한 실제 결제 승인 요청 |
| POST | `/api/v1/payments/success` | 외부 PG사 결제 성공 콜백 처리 및 크레딧 충전 반영 |
| GET | `/api/v1/payments/{id}` | 특정 결제 내역 단건 조회 |
| GET | `/api/v1/payments/order/{orderId}` | 특정 주문 번호에 매핑된 결제 내역 조회 |

## 6. 관리자 API

| Method | Endpoint | 설명 |
|---|---|---|
| GET | `/api/v1/admin/users/overview` | 플랫폼 전체 사용자 현황 요약 데이터 조회 |
| GET | `/api/v1/admin/users` | 플랫폼 전체 사용자 목록 조회 |
| GET | `/api/v1/admin/users/{userId}` | 특정 사용자의 상세 정보 조회 |
| POST | `/api/v1/admin/users` | 관리자가 직접 수동으로 신규 사용자 생성 |
| POST | `/api/v1/admin/users/{userId}/suspend` | 위반 사용자 접속 정지 처리 |
| POST | `/api/v1/admin/users/{userId}/reactivate` | 정지된 사용자 계정 재활성화 처리 |
| POST | `/api/v1/admin/users/{userId}/admin-role/grant` | 특정 사용자에게 관리자 권한(admin role) 부여 |
| POST | `/api/v1/admin/users/{userId}/admin-role/revoke` | 특정 사용자의 관리자 권한 회수 |
| GET | `/api/v1/admin/orders/overview` | 플랫폼 전체 주문 및 매출 현황 요약 조회 |
| GET | `/api/v1/admin/orders` | 플랫폼 전체 주문 내역 목록 조회 |
| PUT | `/api/v1/admin/orders/{id}/status` | 특정 주문의 처리 상태 강제 변경 |
| GET | `/api/v1/admin/credits/overview` | 플랫폼 전체 크레딧 발행 및 소진 현황 요약 |
| GET | `/api/v1/admin/credits/users` | 사용자별로 보유한 크레딧 잔액 목록 조회 |
| POST | `/api/v1/admin/credits/users/{userId}/credit-adjustments` | 관리자 직권으로 특정 사용자의 크레딧 잔액 임의 조정(지급/차감) |
| POST | `/api/v1/admin/credits/users/{userId}/storage-adjustments` | 관리자 직권으로 특정 사용자의 저장공간 한도 조정 |
| GET | `/api/v1/admin/products` | 플랫폼 내 결제 가능한 전체 상품 목록 조회 |
| POST | `/api/v1/admin/products` | 신규 크레딧/구독 상품 생성 |
| PUT | `/api/v1/admin/products/{id}` | 기존 상품 정보(가격, 설명 등) 수정 |
| DELETE | `/api/v1/admin/products/{id}` | 더 이상 판매하지 않는 상품 삭제 |
| GET | `/api/v1/admin/minutes/vendors` | 현재 등록된 외부 AI 및 STT vendor(API 제공자) 설정 목록 조회 |
| POST | `/api/v1/admin/minutes/vendors` | 새로운 AI/STT vendor 연동 정보 생성 |
| PUT | `/api/v1/admin/minutes/vendors/{id}` | 기존 연동된 vendor의 API 키 및 엔드포인트 정보 수정 |
| DELETE | `/api/v1/admin/minutes/vendors/{id}` | 사용하지 않는 vendor 연동 정보 삭제 |
| POST | `/api/v1/admin/minutes/vendors/{id}/activate` | 특정 vendor 설정을 시스템의 기본(active) 연동 대상자로 활성화 |
| GET | `/api/v1/admin/notices` | 서비스 전체에 노출할 공지사항 목록 조회 |
| POST | `/api/v1/admin/notices` | 새로운 공지사항 작성 및 등록 |
| GET | `/api/v1/admin/support-inquiries` | 사용자들이 남긴 고객 문의(CS) 전체 목록 조회 |
| PATCH | `/api/v1/admin/support-inquiries/{id}/answer` | 특정 고객 문의에 대한 관리자 답변 등록 및 상태 변경 |

## 7. API 설명 포인트

면접이나 기술 리뷰 자리에서는 API 목록을 단순히 나열하기보다는, 사용자의 핵심 워크플로우에 따라 아래와 같은 서사(흐름)로 설명하는 것이 좋습니다.

1. 사용자는 `/minutes/async/upload` 엔드포인트를 호출하여 오디오 파일 업로드와 비동기 파이프라인 작업을 한 번에 시작합니다.
2. API 서버는 장시간 대기를 피하기 위해 즉시 HTTP 202 응답과 함께 `jobId`를 반환하며, 실제 무거운 STT 및 AI 연산은 백그라운드의 scheduler가 인계받아 전담합니다.
3. 클라이언트(프론트엔드)는 발급받은 `jobId`를 이용해 `/minutes/async/status/{jobId}`를 주기적으로 polling하며 사용자 화면에 진행 상태(퍼센티지 등)를 실시간으로 업데이트합니다.
4. 백그라운드에서는 STT 변환이 완료되면 곧바로 AI 회의록 생성 로직이 이어 실행되며, 전체 파이프라인이 성공적으로 마무리되면 상태 조회 응답에 `minutesId`가 반환됩니다.
5. 이후 사용자는 생성된 `minutesId`를 바탕으로 `/minutes/{id}/documents?format=PDF|DOCX|HWP`를 호출해 원하는 포맷의 문서를 최종 다운로드하거나 이메일로 전송합니다.
6. 한편, 일반 사용자의 플로우와 철저히 분리된 `/admin/**` API 계층을 통해 관리자는 전체 가입자, 결제된 크레딧, 활성화된 vendor 설정 등을 효율적으로 운영 및 통제할 수 있습니다.
