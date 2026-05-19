# Meeting Flow 핵심 API

Base URL은 다음과 같습니다.

```text
Local Docker: http://localhost:9000/api/v1
Backend direct: http://localhost:8080/api/v1
```

응답은 대체로 다음 공통 envelope를 사용합니다.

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

용도: 사용자가 브라우저에서 녹음을 시작할 때 세션을 생성하거나 복구 모드 세션을 준비합니다.

### 1-3. 오디오 업로드 + 비동기 회의록 생성 시작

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

완료 시:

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

용도: 특정 세션의 오디오를 STT로 변환하고 결과를 저장합니다.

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

용도: 브라우저 또는 외부 STT 연결에서 사용할 짧은 수명의 grant를 발급합니다.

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

용도: 외부 STT 서버가 token의 유효성을 백엔드에 확인할 때 사용합니다.

## 3. 세션 / 녹음 / 복구 API

| Method | Endpoint | 설명 |
|---|---|---|
| POST | `/api/v1/sessions/recording/start` | 녹음 세션 시작 |
| GET | `/api/v1/sessions/recovery` | 복구 가능한 세션 목록 |
| POST | `/api/v1/sessions/{sessionId}/recovery/prepare` | 복구 세션 준비 |
| POST | `/api/v1/sessions/audio/upload` | 오디오 파일 신규 업로드 |
| PUT | `/api/v1/sessions/audio/upload` | 기존 세션 오디오 교체 업로드 |
| GET | `/api/v1/sessions/{sessionId}/audio` | 세션 오디오 조회 |
| GET | `/api/v1/sessions/{sessionId}/audio/download` | 세션 오디오 다운로드 |

## 4. 회의록 / 템플릿 API

| Method | Endpoint | 설명 |
|---|---|---|
| POST | `/api/v1/minutes` | 동기 회의록 생성 |
| GET | `/api/v1/minutes` | 회의록 목록 |
| GET | `/api/v1/minutes/{id}` | 회의록 상세 |
| PATCH | `/api/v1/minutes/{id}` | 회의록 수정 |
| PUT | `/api/v1/minutes/{id}/logo` | 회의록 로고 업로드/교체 |
| DELETE | `/api/v1/minutes/{id}` | 회의록 삭제 |
| POST | `/api/v1/minutes/async` | 기존 세션 기반 비동기 회의록 생성 시작 |
| POST | `/api/v1/minutes/async/upload` | 오디오 업로드 + 비동기 회의록 생성 시작 |
| GET | `/api/v1/minutes/async/status/{jobId}` | 비동기 회의록 작업 상태 |
| POST | `/api/v1/minutes/async/sessions/{sessionId}/recovery` | 복구 세션 기반 비동기 회의록 생성 |
| GET | `/api/v1/templates` | 템플릿 목록 |
| POST | `/api/v1/templates` | 템플릿 생성 |
| GET | `/api/v1/templates/{id}` | 템플릿 상세 |
| PATCH | `/api/v1/templates/{id}` | 템플릿 수정 |
| DELETE | `/api/v1/templates/{id}` | 템플릿 삭제 |
| GET | `/api/v1/template-categories` | 템플릿 카테고리 목록 |

## 5. 결제 / 크레딧 / 지갑 API

| Method | Endpoint | 설명 |
|---|---|---|
| GET | `/api/v1/wallet` | 회사 기준 지갑/크레딧/저장공간 조회 |
| GET | `/api/v1/wallet/transactions` | 지갑 거래 내역 |
| POST | `/api/v1/orders` | 주문 생성 |
| POST | `/api/v1/payments` | 결제 요청 |
| POST | `/api/v1/payments/success` | 결제 성공 확인 및 충전 처리 |
| GET | `/api/v1/payments/{id}` | 결제 조회 |
| GET | `/api/v1/payments/order/{orderId}` | 주문별 결제 조회 |

## 6. 관리자 API

| Method | Endpoint | 설명 |
|---|---|---|
| GET | `/api/v1/admin/users/overview` | 사용자 현황 요약 |
| GET | `/api/v1/admin/users` | 사용자 목록 |
| GET | `/api/v1/admin/users/{userId}` | 사용자 상세 |
| POST | `/api/v1/admin/users` | 사용자 생성 |
| POST | `/api/v1/admin/users/{userId}/suspend` | 사용자 정지 |
| POST | `/api/v1/admin/users/{userId}/reactivate` | 사용자 재활성화 |
| POST | `/api/v1/admin/users/{userId}/admin-role/grant` | 관리자 권한 부여 |
| POST | `/api/v1/admin/users/{userId}/admin-role/revoke` | 관리자 권한 회수 |
| GET | `/api/v1/admin/orders/overview` | 주문 현황 요약 |
| GET | `/api/v1/admin/orders` | 주문 목록 |
| PUT | `/api/v1/admin/orders/{id}/status` | 주문 상태 변경 |
| GET | `/api/v1/admin/credits/overview` | 크레딧 현황 요약 |
| GET | `/api/v1/admin/credits/users` | 사용자별 크레딧 목록 |
| POST | `/api/v1/admin/credits/users/{userId}/credit-adjustments` | 크레딧 조정 |
| POST | `/api/v1/admin/credits/users/{userId}/storage-adjustments` | 저장공간 조정 |
| GET | `/api/v1/admin/products` | 상품 목록 |
| POST | `/api/v1/admin/products` | 상품 생성 |
| PUT | `/api/v1/admin/products/{id}` | 상품 수정 |
| DELETE | `/api/v1/admin/products/{id}` | 상품 삭제 |
| GET | `/api/v1/admin/minutes/vendors` | AI/STT vendor 설정 목록 |
| POST | `/api/v1/admin/minutes/vendors` | vendor 설정 생성 |
| PUT | `/api/v1/admin/minutes/vendors/{id}` | vendor 설정 수정 |
| DELETE | `/api/v1/admin/minutes/vendors/{id}` | vendor 설정 삭제 |
| POST | `/api/v1/admin/minutes/vendors/{id}/activate` | vendor 설정 활성화 |
| GET | `/api/v1/admin/notices` | 공지 목록 |
| POST | `/api/v1/admin/notices` | 공지 생성 |
| GET | `/api/v1/admin/support-inquiries` | 문의 목록 |
| PATCH | `/api/v1/admin/support-inquiries/{id}/answer` | 문의 답변 |

## 7. API 설명 포인트

면접에서는 API를 단순 나열하지 말고 다음 흐름으로 설명하는 것이 좋습니다.

1. 사용자는 `/minutes/async/upload`로 파일 업로드와 작업 시작을 한 번에 처리합니다.
2. 서버는 즉시 `jobId`를 반환하고, 긴 STT/AI 처리는 scheduler가 담당합니다.
3. 프론트는 `/minutes/async/status/{jobId}`를 polling하여 진행 상태를 표시합니다.
4. STT 완료 후 AI 회의록 생성이 이어지고, 완료 시 `minutesId`가 반환됩니다.
5. 사용자는 `/minutes/{id}/documents?format=PDF|DOCX|HWP`로 문서를 생성/다운로드합니다.
6. 관리자는 `/admin/**` API로 사용자, 크레딧, 주문, 상품, 공지, 문의, vendor 설정을 운영합니다.
