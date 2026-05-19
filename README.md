# Meeting Flow

회의 녹음, STT 변환, AI 회의록 생성, 문서 다운로드, 이메일 발송, 크레딧/결제, 관리자 운영 콘솔을 하나의 서비스 흐름으로 연결한 AI 회의록 자동화 플랫폼입니다.

이 프로젝트의 핵심은 단순히 AI API를 호출하는 것이 아니라, 시간이 오래 걸리는 STT/AI 작업을 비동기 job pipeline으로 분리하고, 사용자 화면·관리자 화면·백엔드 API·worker·scheduler·DB·Redis·NGINX를 하나의 실행 가능한 구조로 묶은 것입니다.

## 1. 30초 요약

사용자는 회의 음성 파일을 업로드하거나 녹음 세션을 생성합니다. 백엔드는 세션과 파일을 저장한 뒤 STT 작업을 외부 provider에 제출하고, scheduler가 주기적으로 상태를 polling합니다. STT가 완료되면 AI 회의록 생성 작업을 이어서 실행하고, 결과를 회의록 데이터로 저장합니다. 사용자는 결과를 화면에서 확인하고 PDF/DOCX/HWP 문서로 다운로드하거나 이메일로 전송할 수 있습니다. 관리자는 사용자, 주문, 크레딧, 상품, 공지, 문의, AI/STT vendor 설정을 운영 콘솔에서 관리합니다.

## 2. 내가 구현한 범위

- Spring Boot 기반 백엔드 API 서버
- 회의 세션, 녹음 업로드, 복구 세션, STT 결과 저장 구조
- STT submit/poll 기반 비동기 처리 파이프라인
- AI 회의록 생성 provider adapter 구조
- Ollama OpenAI-compatible adapter와 Google/Gemini 계열 adapter 구조
- 회의록 템플릿, 일정, 사용자 정의 섹션, 로고, 문서 레이아웃 처리
- PDF/DOCX/HWP/TXT 문서 생성 및 이메일 발송 흐름
- 크레딧, 주문, 결제, 지갑, 저장공간 정책
- 사용자 React SPA
- 관리자 React SPA
- Docker Compose 기반 MySQL, Redis, API, worker, scheduler, frontend, admin, NGINX 구성
- NGINX 기반 API proxy, WebSocket proxy, 정적 SPA 서빙, media 서빙
- 백엔드 단위/통합 테스트와 프론트 E2E 테스트 구조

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
- Docker volume 기반 frontend/admin dist 공유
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
# 공개용 예제이므로 실제 운영 secret은 .env.example 값을 복사해 별도 주입합니다.
docker compose -f docker-compose.example.yml up --build

# 3. NGINX health check
curl http://localhost:9000/health

# 4. Spring actuator health
curl http://localhost:9000/actuator/health
```

개별 검증 명령은 다음과 같습니다.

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
| Auth | POST | `/api/v1/auth/login` | 로그인 |
| Auth | POST | `/api/v1/auth/logout` | 로그아웃 |
| Registration | POST | `/api/v1/registration/email-verification/request` | 회원가입 이메일 인증 요청 |
| Session | POST | `/api/v1/sessions/recording/start` | 녹음 세션 시작 |
| Session | POST | `/api/v1/sessions/audio/upload` | 세션 오디오 업로드 |
| Session | GET | `/api/v1/sessions/recovery` | 복구 가능한 녹음 세션 조회 |
| STT | POST | `/api/v1/stt/sessions/{sessionId}/convert` | 세션 오디오 STT 변환 |
| STT Grant | POST | `/api/v1/stt/external-grants/realtime` | 실시간 STT 연결용 grant 발급 |
| Minutes Async | POST | `/api/v1/minutes/async/upload` | 오디오 업로드 + 비동기 회의록 생성 시작 |
| Minutes Async | GET | `/api/v1/minutes/async/status/{jobId}` | 비동기 작업 상태 조회 |
| Minutes | GET | `/api/v1/minutes/{id}` | 회의록 상세 조회 |
| Minutes | PATCH | `/api/v1/minutes/{id}` | 회의록 수정 |
| Documents | GET | `/api/v1/minutes/{id}/documents?format=PDF` | 문서 다운로드 |
| Documents | GET | `/api/v1/minutes/{id}/transcript-source` | 전사 원본 TXT 다운로드 |
| Documents | POST | `/api/v1/minutes/{id}/documents/email` | 회의록 문서 이메일 발송 |
| Templates | GET | `/api/v1/templates` | 회의록 템플릿 목록 |
| Wallet | GET | `/api/v1/wallet` | 회사 지갑/크레딧 조회 |
| Payment | POST | `/api/v1/payments` | 결제 요청 |
| Admin | GET | `/api/v1/admin/users` | 관리자 사용자 목록 |
| Admin | GET | `/api/v1/admin/credits/users` | 관리자 크레딧 사용자 목록 |
| Admin | GET | `/api/v1/admin/minutes/vendors` | 관리자 vendor 설정 목록 |

## 8. 핵심 코드 위치

| 관심사 | 핵심 파일 |
|---|---|
| 애플리케이션 진입점 | `backend/src/main/java/meetings/MeetingsApplication.java` |
| 실행 모드 분리 | `backend/src/main/java/meetings/config/AppModeConfig.java` |
| 비-API 모드 web server 비활성화 | `backend/src/main/java/meetings/config/WebServerConfig.java` |
| 비동기 회의록 API | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` |
| STT→AI 비동기 pipeline | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` |
| polling scheduler | `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java` |
| STT 처리 | `backend/src/main/java/meetings/stt/service/SttServiceImpl.java` |
| 외부 STT grant | `backend/src/main/java/meetings/stt/externalgrant/ExternalSttGrantServiceImpl.java` |
| AI provider adapter | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexClient.java` |
| Ollama/OpenAI-compatible adapter | `backend/src/main/java/meetings/minutes/client/strategy/OllamaOpenAiCompatibleClient.java` |
| 문서 생성 서비스 | `backend/src/main/java/meetings/minutes/service/MinutesDocumentServiceImpl.java` |
| PDF/DOCX/HWP renderer | `backend/src/main/java/meetings/minutes/service/document/renderer/` |
| 결제 처리 | `backend/src/main/java/meetings/payment/service/PaymentServiceImpl.java` |
| 크레딧/지갑 | `backend/src/main/java/meetings/wallet/service/` |
| 사용자 화면 route | `react/routes/AppRoutes.tsx` |
| 사용자 회의 처리 hook | `react/hooks/useMeetingProcess.ts` |
| 사용자 API adapter | `react/api/modules/meetings.ts` |
| 관리자 route | `admin-react/routes/AppRoutes.tsx` |
| 관리자 API adapter | `admin-react/api/modules/admin.ts` |
| Docker Compose | `docker-compose.example.yml` |
| NGINX routing | `nginx/conf.d/default.conf` |

## 9. 이 구조가 좋은 이유

첫째, 장시간 작업을 동기 HTTP 요청에 묶지 않았습니다. 사용자는 `jobId`를 즉시 받고, scheduler가 STT/AI 상태를 polling하면서 단계별 상태를 DB에 저장합니다. 이 구조는 STT와 AI provider 응답 시간이 길어져도 API 서버의 응답 지연을 줄이고 실패 지점을 추적하기 쉽습니다.

둘째, API, worker, scheduler 실행 모드를 분리했습니다. 같은 Spring Boot 애플리케이션을 `APP_MODE`로 나누어 REST API, 비동기 작업, 주기 작업 책임을 분리했습니다. 특히 scheduler 모드에서만 polling 작업을 실행하도록 구성해 API 노드와 주기 작업 책임이 섞이지 않도록 했습니다.

셋째, provider 의존성을 adapter 계층으로 격리했습니다. STT client, AI client, Ollama OpenAI-compatible client를 서비스 도메인에서 분리해 provider가 바뀌어도 핵심 회의록 도메인 로직의 변경을 줄였습니다.

넷째, 사용자 서비스와 관리자 서비스를 분리했습니다. 사용자 React SPA는 회의 생성·편집·다운로드에 집중하고, 관리자 React SPA는 사용자/주문/크레딧/상품/공지/문의/vendor 운영에 집중합니다.

다섯째, Docker Compose와 NGINX로 재현 가능한 실행 구조를 만들었습니다. MySQL, Redis, API, worker, scheduler, frontend, admin, NGINX를 compose로 묶고, NGINX에서 `/`, `/admin`, `/api`, `/ws`, `/media` 경로를 나누어 실제 서비스에 가까운 라우팅 구조를 구성했습니다.

## 10. 포트폴리오 어필 문장

> Spring Boot 백엔드를 중심으로 STT/AI 비동기 처리 파이프라인, 사용자 React SPA, 관리자 React SPA, 문서 생성, 결제/크레딧, Docker Compose/NGINX 실행 환경까지 end-to-end로 구현했습니다.

> 단순 AI API 호출이 아니라, provider submit/poll, job 상태 관리, 실패 처리, 문서 생성, 이메일 발송, 관리자 운영까지 연결된 서비스형 AI 프로젝트입니다.

> 외부 STT/AI provider는 adapter 계층으로 분리하여 vendor 변경과 테스트 가능성을 고려했고, 장시간 작업은 scheduler 기반 polling pipeline으로 설계했습니다.

## 11. 공개 저장소 주의사항

공개 저장소에는 실제 운영 도메인, vendor명, API key, JWT secret, DB password, 실제 음성 파일, 실제 transcript, 로그, `.env`, 빌드 산출물, `.gradle`, `build`, `bin`, `node_modules`, 민감한 provider 설정을 포함하지 않습니다. 공개용 repository는 `.env.example`, `docker-compose.example.yml`, sanitized NGINX config, mock 또는 example 설정만 포함해야 합니다.
