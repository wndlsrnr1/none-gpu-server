# Meeting Flow

이 프로젝트는 회의 녹음, STT 변환, AI 회의록 생성, 문서 다운로드, 이메일 발송, 크레딧 및 결제 처리, 그리고 관리자 운영 콘솔까지 모두 하나의 서비스 흐름으로 연결한 AI 회의록 자동화 플랫폼입니다.

단순히 AI API를 호출하는 데 그치지 않고, 처리 시간이 긴 STT와 AI 작업을 비동기 job pipeline으로 분리하여 설계한 것이 이 프로젝트의 핵심입니다. 또한, 사용자 화면, 관리자 화면, 백엔드 API, worker, scheduler, DB, Redis, NGINX를 모두 아울러서 하나의 독립적으로 실행 가능한 구조로 통합했습니다.

## 1. 30초 요약

사용자는 회의 음성 파일을 업로드하거나 시스템 내에서 직접 녹음 세션을 생성할 수 있습니다. 백엔드는 해당 세션과 파일을 저장한 다음, 외부 provider에 STT 작업을 제출(submit)하며, scheduler가 주기적으로 작업 상태를 polling합니다. STT 변환이 완료되면 곧바로 AI 회의록 생성 작업이 이어지며, 최종 결과물은 회의록 데이터베이스에 저장됩니다. 사용자는 완성된 결과를 화면에서 확인하고 PDF, DOCX, HWP 등 다양한 문서 포맷으로 다운로드하거나 이메일로 전송할 수 있습니다. 한편, 관리자는 운영 콘솔을 통해 사용자 정보, 주문 및 결제 내역, 크레딧, 상품, 공지사항, 고객 문의, 그리고 AI 및 STT vendor 설정을 종합적으로 관리할 수 있습니다.

## 2. 내가 구현한 범위

- Spring Boot 기반의 백엔드 API 서버 구축
- 회의 세션 관리, 녹음 파일 업로드, 복구 세션 처리 및 STT 결과 저장 구조 설계
- STT submit 및 poll 기반의 비동기 처리 파이프라인 구현
- AI 회의록 생성을 위한 provider adapter 구조 적용
- Ollama의 OpenAI-compatible adapter 및 Google/Gemini 계열 adapter 구조 설계
- 회의록 템플릿, 일정, 사용자 정의 섹션, 회사 로고 및 문서 레이아웃 처리 기능
- PDF, DOCX, HWP, TXT 등 다양한 문서 생성 및 이메일 발송 흐름 구현
- 크레딧, 주문, 결제, 지갑 내역 및 저장공간 정책 관리 기능
- 사용자용 React SPA 개발
- 관리자용 React SPA 개발
- Docker Compose를 활용한 MySQL, Redis, API, worker, scheduler, frontend, admin, NGINX 환경 구성
- NGINX를 이용한 API proxy, WebSocket proxy, 정적 SPA 파일 서빙 및 media 파일 서빙 처리
- 백엔드 단위 테스트 및 통합 테스트 구조와 프론트엔드 E2E 테스트 환경 구축

## 3. 전체 아키텍처

```mermaid
flowchart LR
    user["사용자 브라우저\nReact SPA"] --> nginx["Docker NGINX\n/ /admin /api /ws /media"]
    admin["관리자 브라우저\nAdmin React SPA"] --> nginx

    nginx --> frontend["frontend dist\nreact/"]
    nginx --> adminfe["admin dist\nadmin-react/"]
    nginx --> api["Spring API\nAPP_MODE=api"]
    nginx --> media["uploaded_media volume"]

    api --> mysql[("MySQL")]
    api --> redis[("Redis")]
    api --> storage["File Storage\n/app/volumes"]

    scheduler["Spring Scheduler\nAPP_MODE=scheduler"] --> mysql
    scheduler --> pipeline["MinutesAsyncPipelineService"]
    pipeline --> stt["External STT Provider\nsubmit / poll"]
    pipeline --> ai["AI Provider Adapter\nGemini / Ollama-compatible"]
    pipeline --> documents["Document Renderer\nPDF / DOCX / HWP / TXT"]

    worker["Spring Worker\nAPP_MODE=worker"] --> mysql
    worker --> redis

    api --> wallet["Wallet / Order / Payment"]
    api --> adminapi["Admin APIs"]
```

## 4. 핵심 처리 흐름

```mermaid
sequenceDiagram
    participant U as User React
    participant N as NGINX
    participant API as Spring API
    participant DB as MySQL
    participant SCH as Scheduler
    participant STT as STT Provider
    participant AI as AI Provider

    U->>N: 오디오 업로드 + 회의록 생성 요청
    N->>API: POST /api/v1/minutes/async/upload
    API->>DB: session, file, async job 저장
    API-->>U: 202 Accepted + jobId
    API->>STT: STT async submit
    STT-->>API: externalJobId
    API->>DB: job RUNNING 저장

    loop polling
        SCH->>DB: nextPollAt 대상 job 조회
        SCH->>STT: STT 상태 조회
    end

    STT-->>SCH: transcript 완료
    SCH->>DB: STT 결과 저장
    SCH->>AI: 회의록 생성 submit

    loop AI polling
        SCH->>AI: AI 생성 상태 조회
    end

    AI-->>SCH: 회의록 결과
    SCH->>DB: minutes 저장, job SUCCEEDED
    U->>N: GET /api/v1/minutes/async/status/{jobId}
    N->>API: 상태 조회
    API-->>U: minutesId + result
```

## 5. 기술 스택

### Backend

- Java 17
- Spring Boot 3.4.x
- Spring Web, Spring Security, Spring Validation
- Spring Data JPA, QueryDSL
- Spring Data Redis
- Spring WebSocket
- Spring Mail
- SpringDoc OpenAPI / Swagger UI
- MySQL, H2 test
- JWT
- Apache Tika, OpenHTMLToPDF, Apache POI, hwplib
- Gradle

### Frontend

- React 19
- TypeScript
- Vite
- React Router
- TanStack Query
- Axios
- React Hook Form, Zod
- jsPDF, html2canvas, docx
- Playwright

### Admin

- React 19
- TypeScript
- Vite
- TanStack Query
- Axios
- React Router
- Recharts
- Playwright

### Infra

- Docker Compose
- NGINX
- MySQL 8
- Redis 7
- Docker volume 기반 frontend 및 admin dist 공유
- Docker volume 기반 media 파일 공유

## 문서 바로가기

- [아키텍처 다이어그램](docs/architecture.md)
- [실행 명령](docs/run-commands.md)
- [핵심 API](docs/core-api.md)
- [핵심 코드 위치](docs/core-code-map.md)
- [배포 구조](docs/deployment.md)
- [Host NGINX 예제](docs/nginx-host.example.conf)
- [면접 3분 설명 스크립트](docs/interview-brief.md)

## 6. 빠른 실행

```bash
# 1. 전체 compose 설정 검증
cd meeting
docker compose -f docker-compose.example.yml config

# 2. 전체 서비스 실행
# 공개용 예제이므로 실제 운영 secret은 .env.example 값을 복사해 별도로 주입해야 합니다.
docker compose -f docker-compose.example.yml up --build

# 3. NGINX health check
curl http://localhost:9000/health

# 4. Spring actuator health
curl http://localhost:9000/actuator/health
```

개별 애플리케이션의 검증 명령은 다음과 같습니다.

```bash
# Backend
cd backend
./gradlew clean test

# User frontend
cd ../react
npm ci
npm run build
npm run test:e2e:list

# Admin frontend
cd ../admin-react
npm ci
npm run build
npm run test:e2e:list
```

## 7. 핵심 API

| 영역 | Method | Endpoint | 설명 |
|---|---:|---|---|
| Auth | POST | `/api/v1/auth/login` | 로그인 처리 |
| Auth | POST | `/api/v1/auth/logout` | 로그아웃 처리 |
| Registration | POST | `/api/v1/registration/email-verification/request` | 회원가입을 위한 이메일 인증 요청 |
| Session | POST | `/api/v1/sessions/recording/start` | 새로운 녹음 세션 시작 |
| Session | POST | `/api/v1/sessions/audio/upload` | 활성화된 세션의 오디오 파일 업로드 |
| Session | GET | `/api/v1/sessions/recovery` | 중단되어 복구 가능한 녹음 세션 조회 |
| STT | POST | `/api/v1/stt/sessions/{sessionId}/convert` | 세션 오디오에 대한 STT 변환 요청 |
| STT Grant | POST | `/api/v1/stt/external-grants/realtime` | 실시간 STT 연결을 위한 grant 토큰 발급 |
| Minutes Async | POST | `/api/v1/minutes/async/upload` | 오디오 파일 업로드 및 비동기 회의록 생성 동시 시작 |
| Minutes Async | GET | `/api/v1/minutes/async/status/{jobId}` | 진행 중인 비동기 작업의 상태 조회 |
| Minutes | GET | `/api/v1/minutes/{id}` | 생성된 회의록 상세 정보 조회 |
| Minutes | PATCH | `/api/v1/minutes/{id}` | 회의록 내용 수정 |
| Documents | GET | `/api/v1/minutes/{id}/documents?format=PDF` | 지정한 포맷으로 완성된 회의록 문서 다운로드 |
| Documents | GET | `/api/v1/minutes/{id}/transcript-source` | 화자 분리된 STT 전사 원본(TXT) 다운로드 |
| Documents | POST | `/api/v1/minutes/{id}/documents/email` | 생성된 회의록 문서를 지정한 이메일로 발송 |
| Templates | GET | `/api/v1/templates` | 사용 가능한 회의록 템플릿 목록 조회 |
| Wallet | GET | `/api/v1/wallet` | 현재 로그인한 회사의 지갑 및 크레딧 잔액 조회 |
| Payment | POST | `/api/v1/payments` | 새로운 결제 요청 생성 |
| Admin | GET | `/api/v1/admin/users` | 관리자용 전체 사용자 목록 조회 |
| Admin | GET | `/api/v1/admin/credits/users` | 관리자용 사용자별 크레딧 현황 목록 조회 |
| Admin | GET | `/api/v1/admin/minutes/vendors` | 관리자용 AI 및 STT vendor 설정 목록 조회 |

## 8. 핵심 코드 위치

| 관심사 | 핵심 파일 |
|---|---|
| 애플리케이션 진입점 | `backend/src/main/java/meetings/MeetingsApplication.java` |
| 실행 모드 분리 설정 | `backend/src/main/java/meetings/config/AppModeConfig.java` |
| 비-API 모드 web server 비활성화 | `backend/src/main/java/meetings/config/WebServerConfig.java` |
| 비동기 회의록 API 컨트롤러 | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` |
| STT에서 AI로 이어지는 비동기 pipeline | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` |
| polling scheduler 구현 | `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java` |
| STT 처리 서비스 | `backend/src/main/java/meetings/stt/service/SttServiceImpl.java` |
| 외부 STT grant 발급 로직 | `backend/src/main/java/meetings/stt/externalgrant/ExternalSttGrantServiceImpl.java` |
| AI provider adapter (Google/Gemini) | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexClient.java` |
| Ollama 및 OpenAI-compatible adapter | `backend/src/main/java/meetings/minutes/client/strategy/OllamaOpenAiCompatibleClient.java` |
| 문서 생성 서비스 핵심 로직 | `backend/src/main/java/meetings/minutes/service/MinutesDocumentServiceImpl.java` |
| PDF, DOCX, HWP renderer 구현체 | `backend/src/main/java/meetings/minutes/service/document/renderer/` |
| 결제 처리 서비스 | `backend/src/main/java/meetings/payment/service/PaymentServiceImpl.java` |
| 크레딧 및 지갑 관리 서비스 | `backend/src/main/java/meetings/wallet/service/` |
| 사용자 화면 route 설정 | `react/routes/AppRoutes.tsx` |
| 사용자 화면 회의 처리 훅 | `react/hooks/useMeetingProcess.ts` |
| 사용자 화면 API adapter | `react/api/modules/meetings.ts` |
| 관리자 화면 route 설정 | `admin-react/routes/AppRoutes.tsx` |
| 관리자 화면 API adapter | `admin-react/api/modules/admin.ts` |
| 전체 서비스 Docker Compose 구성 | `docker-compose.example.yml` |
| NGINX routing 설정 파일 | `nginx/conf.d/default.conf` |

## 9. 이 구조가 좋은 이유

첫째, 처리 시간이 긴 작업을 동기적인 HTTP 요청에 묶어두지 않았습니다. 사용자는 요청 직후 `jobId`를 즉시 응답받으며, scheduler가 백그라운드에서 STT와 AI 생성 상태를 지속적으로 polling하며 단계별 진행 상황을 DB에 기록합니다. 이러한 구조는 외부 STT나 AI provider의 응답 지연이 발생하더라도 API 서버의 가용성을 유지시켜주며, 실패가 발생한 지점을 명확히 추적할 수 있도록 돕습니다.

둘째, 단일 Spring Boot 애플리케이션 내에서 API, worker, scheduler 등 실행 모드를 깔끔하게 분리했습니다. `APP_MODE` 환경 변수를 활용하여 REST API 서비스, 비동기 작업 처리, 그리고 주기적인 스케줄링 작업의 책임을 독립적으로 나누었습니다. 특히, scheduler 모드로 실행된 인스턴스에서만 polling 작업을 수행하도록 구성함으로써 트래픽을 처리하는 API 노드에 부하가 집중되거나 책임이 혼재되는 것을 방지했습니다.

셋째, 외부 provider에 대한 의존성을 adapter 계층으로 안전하게 격리했습니다. STT client, AI client, 그리고 Ollama와 같은 OpenAI-compatible client를 핵심 서비스 도메인과 분리하여 구현했습니다. 이 덕분에 향후 이용하는 AI provider가 변경되더라도 회의록 처리라는 핵심 도메인 로직의 수정을 최소화할 수 있습니다.

넷째, 일반 사용자 대상 서비스와 관리자용 서비스를 완전히 분리했습니다. 사용자용 React SPA는 회의 생성, 편집, 결과물 다운로드 등 핵심 기능에 집중하도록 구성한 반면, 관리자용 React SPA는 전체 사용자 관리, 주문 및 크레딧 현황 파악, 상품 및 공지사항 관리, 문의 응대, 그리고 vendor 운영 등 관리 목적의 기능에 집중하도록 명확히 나누어 개발했습니다.

다섯째, Docker Compose와 NGINX를 결합하여 언제 어디서든 재현 가능한 실행 구조를 완성했습니다. MySQL, Redis, API 서버, worker, scheduler, 사용자 frontend, 관리자 admin, 그리고 NGINX 라우터까지 모든 구성 요소를 하나의 compose 파일로 묶었습니다. 또한, NGINX를 통해 `/`, `/admin`, `/api`, `/ws`, `/media` 등의 경로를 세밀하게 분기하여 실제 운영 환경의 라우팅 구조를 로컬에서도 동일하게 테스트할 수 있도록 구성했습니다.

## 10. 포트폴리오 어필 문장

> Spring Boot 백엔드를 중심으로 구성한 STT 및 AI 비동기 처리 파이프라인부터 사용자 및 관리자용 React SPA, 다양한 포맷의 문서 생성, 결제와 크레딧 시스템, 그리고 Docker Compose와 NGINX를 활용한 실행 환경까지 전체 시스템을 end-to-end로 직접 설계하고 구현했습니다.

> 단순히 AI API를 호출하는 단편적인 애플리케이션이 아니라, providerへの 작업 제출(submit)과 상태 확인(poll), 안정적인 job 상태 관리, 에러 및 실패 처리 파이프라인, 비동기 문서 생성과 이메일 발송, 그리고 관리자를 위한 운영 콘솔까지 모두 유기적으로 연결된 실무 수준의 서비스형 AI 프로젝트입니다.

> 외부 STT 및 AI provider와의 연동은 adapter 계층으로 분리해 향후 vendor 변경과 모의 테스트(mocking)에 유연하게 대응할 수 있도록 설계했으며, 장시간이 소요되는 작업은 scheduler 기반의 polling pipeline으로 안전하게 분리했습니다.

## 11. 공개 저장소 주의사항

이 공개 저장소에는 실제 서비스의 운영 도메인, 구체적인 vendor 이름, API key, JWT secret, DB password, 사용자들의 실제 음성 파일 및 transcript 결과물 등 민감한 운영 데이터를 일절 포함하지 않습니다. 또한 서버 로그, `.env` 파일, 빌드 산출물(`.gradle`, `build`, `bin`), `node_modules` 폴더 및 보안상 민감할 수 있는 provider 세부 설정도 모두 제외되었습니다. 공개용 repository는 오직 환경 변수 샘플(`.env.example`), 예제용 compose 설정(`docker-compose.example.yml`), 무해화된(sanitized) NGINX config 파일, 그리고 시스템을 이해하기 위한 mock 데이터나 예제 설정만을 제공합니다.
