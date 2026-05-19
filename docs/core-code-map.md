# Meeting Flow 핵심 코드 위치

이 문서는 면접관 또는 코드 리뷰어가 프로젝트를 빠르게 읽을 수 있도록 핵심 파일과 읽는 순서를 정리한 문서입니다.

## 1. 가장 먼저 볼 파일 5개

| 순서 | 파일 | 봐야 하는 이유 |
|---:|---|---|
| 1 | `docker-compose.example.yml` | 전체 서비스가 어떤 컨테이너 단위로 실행되는지 확인할 수 있습니다. |
| 2 | `nginx/conf.d/default.conf` | `/`, `/admin`, `/api`, `/ws`, `/media` 라우팅 구조를 확인할 수 있습니다. |
| 3 | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` | 사용자가 회의록 생성을 시작하는 API 진입점입니다. |
| 4 | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` | STT submit/poll, AI submit/poll, 실패 처리, 결과 저장이 모여 있는 핵심 파이프라인입니다. |
| 5 | `react/hooks/useMeetingProcess.ts` | 프론트에서 파일 선택, 템플릿 선택, 비동기 처리 시작을 연결하는 핵심 hook입니다. |

## 2. 백엔드 전체 구조

```text
backend/src/main/java/meetings/
  accounts/        # 회원가입, 로그인, JWT, 사용자, 회사/부서/멤버십
  session/         # 회의 세션, 녹음 업로드, 복구 세션, WebSocket 백업
  stt/             # STT 변환, 외부 STT client, grant/introspection
  minutes/         # 회의록 생성, AI provider, 비동기 pipeline, 문서 생성
  template/        # 회의록 템플릿, 카테고리
  wallet/          # 크레딧, 저장공간, 거래 내역
  order/           # 주문
  payment/         # 결제 mock PG, 성공 확인, 결제 이벤트
  product/         # 상품
  notice/          # 공지
  support/         # 문의
  admin/           # 관리자 API
  storage/         # 파일 저장, 다운로드, retention
  config/          # APP_MODE, security, async, scheduler, web server 설정
  common/          # 공통 응답, 예외, 문서 관련 공통 로직
```

## 3. 실행 모드 / 인프라 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| Spring Boot entry point | `backend/src/main/java/meetings/MeetingsApplication.java` | `@SpringBootApplication`, `@EnableAsync` 기반 앱 시작점 |
| 실행 모드 판단 | `backend/src/main/java/meetings/config/AppModeConfig.java` | `APP_MODE=api/worker/scheduler/migrate` 값 관리 |
| 비-API 모드 web server 비활성화 | `backend/src/main/java/meetings/config/WebServerConfig.java` | worker/scheduler/migrate 모드에서 HTTP server를 불필요하게 열지 않도록 분리 |
| Scheduler 활성화 | `backend/src/main/java/meetings/config/SchedulerRunner.java` | `APP_MODE=scheduler`일 때 주기 작업 활성화 |
| Worker 모드 | `backend/src/main/java/meetings/config/WorkerRunner.java` | worker 실행 모드 구분 |
| Docker Compose | `docker-compose.example.yml` | db, redis, api, worker, scheduler, frontend, admin-frontend, nginx 구성 |
| NGINX route | `nginx/conf.d/default.conf` | API reverse proxy, WebSocket proxy, media/static serving |

## 4. AI/STT 비동기 파이프라인 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 비동기 회의록 API | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` | `POST /minutes/async`, `POST /minutes/async/upload`, `GET /status/{jobId}` |
| pipeline service interface | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineService.java` | 비동기 작업 시작/조회/poll 계약 |
| pipeline 구현 | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` | 작업 생성, STT submit, STT poll, AI submit, AI poll, 실패/성공 처리 |
| async job entity | `backend/src/main/java/meetings/minutes/entity/MinutesAsyncJob.java` | job 상태, STT 상태, AI 상태, externalJobId, nextPollAt 저장 |
| async job status | `backend/src/main/java/meetings/minutes/entity/MinutesAsyncJobStatus.java` | PENDING/RUNNING/SUCCEEDED/FAILED 등 상태 정의 |
| async job repository | `backend/src/main/java/meetings/minutes/repository/MinutesAsyncJobRepository.java` | polling 대상 조회, pending 복구 대상 조회 |
| polling scheduler | `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java` | `nextPollAt` 기준 작업 polling, stuck PENDING 복구 |

## 5. STT 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| STT API | `backend/src/main/java/meetings/stt/controller/SttController.java` | 세션 기준 STT 변환/조회 API |
| STT service | `backend/src/main/java/meetings/stt/service/SttServiceImpl.java` | 파일 조회, STT 호출, STT 결과 저장/교체 |
| STT client interface | `backend/src/main/java/meetings/stt/client/SttClient.java` | 동기 STT client 계약 |
| STT async client interface | `backend/src/main/java/meetings/stt/client/SttAsyncClient.java` | submit/poll 기반 STT 계약 |
| Weble STT client | `backend/src/main/java/meetings/stt/client/weble/WebleSttClient.java` | 외부 STT provider 동기 adapter |
| Weble async STT client | `backend/src/main/java/meetings/stt/client/weble/WebleSttAsyncClient.java` | 외부 STT provider 비동기 adapter |
| STT grant controller | `backend/src/main/java/meetings/stt/externalgrant/controller/ExternalSttGrantController.java` | realtime grant 발급, introspection API |
| STT grant service | `backend/src/main/java/meetings/stt/externalgrant/ExternalSttGrantServiceImpl.java` | session 권한 검증, token 발급/검증 |
| STT HTTP config | `backend/src/main/java/meetings/stt/config/SttConfig.java` | 장시간 STT 호출용 RestTemplate timeout 설정 |

## 6. AI provider 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| AI service | `backend/src/main/java/meetings/minutes/service/MinutesAiServiceImpl.java` | active vendor 설정을 읽고 AI client 선택 |
| AI client interface | `backend/src/main/java/meetings/minutes/client/MinutesClient.java` | 동기 회의록 생성 client 계약 |
| AI async client interface | `backend/src/main/java/meetings/minutes/client/MinutesAsyncClient.java` | AI submit/poll client 계약 |
| Google/Gemini client | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexClient.java` | Google/Gemini 계열 provider adapter |
| Google async wrapper | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexAsyncClient.java` | ThreadPool + Future 기반 AI async adapter |
| Ollama compatible client | `backend/src/main/java/meetings/minutes/client/strategy/OllamaOpenAiCompatibleClient.java` | OpenAI-compatible chat completions 형식으로 Ollama 호출 |
| AI response parser | `backend/src/main/java/meetings/minutes/client/util/AiResponseParser.java` | AI 응답을 회의록 구조로 parsing |
| Provider error classifier | `backend/src/main/java/meetings/minutes/client/error/` | provider 실패를 사용자 메시지/개발자 상세로 분리 |
| Vendor config service | `backend/src/main/java/meetings/minutes/service/VendorConfigServiceImpl.java` | 활성 vendor 설정 조회/관리 |
| Admin vendor config | `backend/src/main/java/meetings/admin/minutes/controller/AdminVendorConfigController.java` | 관리자 vendor 설정 CRUD/활성화 API |

## 7. 회의록 / 문서 생성 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 회의록 API | `backend/src/main/java/meetings/minutes/controller/MinutesController.java` | 회의록 생성, 조회, 수정, 문서 다운로드, 이메일 발송 |
| 회의록 service | `backend/src/main/java/meetings/minutes/service/MinutesServiceImpl.java` | 회의록 생성/조회/수정/삭제 도메인 로직 |
| 회의록 persistence | `backend/src/main/java/meetings/minutes/service/MinutesPersistenceService.java` | AI 결과를 minutes entity로 저장 |
| prompt service | `backend/src/main/java/meetings/minutes/service/MinutesPromptService.java` | AI prompt 구성 |
| document service | `backend/src/main/java/meetings/minutes/service/MinutesDocumentServiceImpl.java` | PDF/DOCX/HWP/TXT 문서 생성/조회 |
| email service | `backend/src/main/java/meetings/minutes/service/MinutesDocumentEmailServiceImpl.java` | 문서 생성 후 수신자 이메일 발송 |
| document context | `backend/src/main/java/meetings/minutes/service/document/MinutesDocumentContextAssembler.java` | 문서 생성에 필요한 데이터 조립 |
| PDF renderer | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesPdfRenderer.java` | PDF 렌더링 |
| DOCX renderer | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesDocxRenderer.java` | DOCX 렌더링 |
| HWP renderer | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesHwpRenderer.java` | HWP 렌더링 |
| layout contract | `backend/src/main/resources/layout/minutes-layout-contract.v1.json` | 문서 레이아웃 규격 |

## 8. 사용자 React 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| App entry | `react/index.tsx` | React 앱 entry |
| route config | `react/routes/AppRoutes.tsx` | 사용자 페이지 route 전체 |
| API base config | `react/config/environment.ts` | 개발/운영 API base URL 설정 |
| Axios instance | `react/api/axiosInstance.ts` | 인증 header, refresh token header, 401 처리 |
| API aggregator | `react/api/controller.ts` | API module 통합 |
| 회의 처리 hook | `react/hooks/useMeetingProcess.ts` | 파일 선택, 녹음 완료, 템플릿 선택, async upload 시작 |
| 회의 API module | `react/api/modules/meetings.ts` | `/minutes`, `/sessions`, `/minutes/async` 연동 |
| STT API module | `react/api/modules/stt.ts` | STT convert/status/grant API 연동 |
| 생성 진행 화면 | `react/pages/meeting/GeneratingPage.tsx` | job status polling, 완료 시 preview 이동 |
| 템플릿 선택 | `react/pages/meeting/TemplateSelectionPage.tsx` | template 선택 후 async processing 시작 |
| 회의록 편집 | `react/pages/meetings/MeetingEditPage.tsx` | 회의록 수정 화면 |
| 기록/문서 목록 | `react/pages/records/` | 회의/오디오/문서 기록 화면 |
| 문서 action hook | `react/hooks/useMinutesDocumentActions.ts` | 문서 다운로드/이메일 등 액션 |
| E2E tests | `react/e2e/` | 사용자 플로우 contract/visual tests |

## 9. 관리자 React 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| App entry | `admin-react/index.tsx` | 관리자 앱 entry |
| route config | `admin-react/routes/AppRoutes.tsx` | 관리자 페이지 route 전체 |
| layout | `admin-react/layout/AdminLayout.tsx` | 관리자 레이아웃 |
| Axios instance | `admin-react/api/axiosInstance.ts` | 관리자 API 인증/에러 처리 |
| Admin API module | `admin-react/api/modules/admin.ts` | 주문, 상품, 사용자, vendor, 공지, 문의 API 통합 |
| Dashboard | `admin-react/pages/dashboard/DashboardPage.tsx` | 관리자 대시보드 |
| Users | `admin-react/pages/users/UsersPage.tsx` | 사용자 관리 |
| Credits | `admin-react/pages/credits/CreditsPage.tsx` | 크레딧 관리 |
| Orders | `admin-react/pages/orders/OrdersPage.tsx` | 주문 관리 |
| Products | `admin-react/pages/products/ProductsPage.tsx` | 상품 관리 |
| Vendor config | `admin-react/pages/vendors/VendorManagementPage.tsx` | AI/STT vendor 설정 관리 |
| Support | `admin-react/pages/support-inquiries/SupportInquiriesPage.tsx` | 문의 관리 |
| Notices | `admin-react/pages/notices/NoticesPage.tsx` | 공지 관리 |
| E2E tests | `admin-react/e2e/` | 관리자 구조/워크플로우/visual tests |

## 10. 테스트 코드 위치

| 영역 | 위치 | 특징 |
|---|---|---|
| Backend unit/integration | `backend/src/test/java/meetings/` | accounts, admin, minutes, stt, wallet, payment, storage 등 도메인별 테스트 |
| Backend e2e | `backend/src/test/java/meetings/e2e/` | 실제 HTTP 기반 인증/STT/minutes flow 검증 구조 |
| User frontend e2e | `react/e2e/` | 인증, 회의 생성, 문서 UI, 템플릿, 복구 플로우 contract test |
| Admin frontend e2e | `admin-react/e2e/` | 관리자 구조, 동적 컨텐츠, workflow, visual 검증 |

## 11. 코드 리뷰에서 강조할 구현 장점

첫째, `MinutesAsyncPipelineServiceImpl`은 긴 작업을 단계별 상태로 나누어 저장합니다. STT submit, STT poll, AI submit, AI poll, email/document 후처리까지 실패 지점을 나눠 추적할 수 있습니다.

둘째, `MinutesAsyncPollingScheduler`는 `nextPollAt` 기준으로 처리할 작업만 조회하고, stuck PENDING job을 복구하는 흐름을 포함합니다. 한 job에서 예외가 발생해도 전체 polling loop가 중단되지 않도록 개별 try-catch를 둔 점이 실무적입니다.

셋째, `OllamaOpenAiCompatibleClient`는 도메인 서비스가 provider wire format에 직접 의존하지 않도록 adapter로 격리합니다. OpenAI-compatible 요청 형식으로 모델명, temperature, max_tokens, response_format 등을 조립하고 응답 parsing을 별도 utility에 위임합니다.

넷째, 문서 생성은 PDF/DOCX/HWP renderer를 분리했습니다. 하나의 회의록 데이터를 여러 포맷으로 변환하는 책임을 renderer 계층으로 나누어 확장성을 확보했습니다.

다섯째, 사용자 React와 관리자 React를 분리했습니다. 사용자 앱은 회의록 생성/편집/다운로드에 집중하고, 관리자 앱은 운영 데이터 관리에 집중해 책임이 명확합니다.

여섯째, Docker Compose에서 같은 백엔드 이미지를 `api`, `worker`, `scheduler`, `migrate` 역할로 실행합니다. 이는 하나의 코드베이스를 역할별 프로세스로 분리하는 방식이며, API 요청 처리와 주기 작업을 분리한다는 점에서 운영 관점의 설계 의도가 드러납니다.
