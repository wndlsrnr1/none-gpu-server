# Meeting Flow 핵심 코드 위치

이 문서는 면접관이나 코드 리뷰어가 프로젝트 전체 구조를 빠르게 파악할 수 있도록 핵심 파일들의 위치와 읽는 순서를 정리한 가이드입니다.

## 1. 가장 먼저 볼 파일 5개

| 순서 | 파일 | 봐야 하는 이유 |
|---:|---|---|
| 1 | `docker-compose.example.yml` | 전체 서비스가 어떤 컨테이너 단위로 구성되어 실행되는지 한눈에 파악할 수 있습니다. |
| 2 | `nginx/conf.d/default.conf` | `/`, `/admin`, `/api`, `/ws`, `/media` 등 각 경로에 대한 라우팅 구조를 확인할 수 있습니다. |
| 3 | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` | 사용자가 회의록 생성을 요청할 때 호출되는 API의 첫 진입점입니다. |
| 4 | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` | STT submit 및 poll, AI submit 및 poll, 실패 처리, 그리고 결과 저장이 모여 있는 핵심 파이프라인 로직입니다. |
| 5 | `react/hooks/useMeetingProcess.ts` | 프론트엔드에서 파일 선택, 템플릿 지정, 비동기 작업 시작 등 핵심 플로우를 연결해 주는 hook입니다. |

## 2. 백엔드 전체 구조

```text
backend/src/main/java/meetings/
  accounts/        # 회원가입, 로그인, JWT, 사용자 관리 및 회사/부서/멤버십 도메인
  session/         # 회의 세션 관리, 녹음 업로드, 세션 복구 및 WebSocket 백업 기능
  stt/             # STT 변환, 외부 STT client 연동, 권한 grant 및 introspection
  minutes/         # 회의록 생성, AI provider 연동, 비동기 pipeline 구현 및 문서 생성 로직
  template/        # 회의록 템플릿 및 카테고리 관리
  wallet/          # 크레딧, 저장공간 정책, 거래 내역 관리
  order/           # 주문 처리
  payment/         # 결제 mock PG 연동, 결제 성공 확인 및 이벤트 처리
  product/         # 상품 관리
  notice/          # 공지사항 관리
  support/         # 사용자 문의 처리
  admin/           # 관리자용 전용 API 모음
  storage/         # 파일 저장, 다운로드 및 데이터 보존(retention) 관리
  config/          # APP_MODE, 보안, 비동기 설정, scheduler 및 web server 환경 설정
  common/          # 공통 응답 포맷, 예외 처리, 문서 관련 공통 유틸리티
```

## 3. 실행 모드 및 인프라 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| Spring Boot 진입점 | `backend/src/main/java/meetings/MeetingsApplication.java` | `@SpringBootApplication` 및 `@EnableAsync` 기반의 애플리케이션 시작점 |
| 실행 모드 판별 | `backend/src/main/java/meetings/config/AppModeConfig.java` | `APP_MODE` (api, worker, scheduler, migrate) 환경 변수 값 관리 |
| 비-API 모드 시 web server 비활성화 | `backend/src/main/java/meetings/config/WebServerConfig.java` | worker, scheduler, migrate 모드로 구동될 때 불필요한 HTTP server를 띄우지 않도록 제어 |
| Scheduler 활성화 | `backend/src/main/java/meetings/config/SchedulerRunner.java` | `APP_MODE=scheduler`일 때만 백그라운드 주기 작업 활성화 |
| Worker 모드 | `backend/src/main/java/meetings/config/WorkerRunner.java` | worker 실행 모드 구분용 설정 |
| Docker Compose 구성 | `docker-compose.example.yml` | db, redis, api, worker, scheduler, frontend, admin-frontend, nginx 컨테이너 구성 정의 |
| NGINX 라우팅 설정 | `nginx/conf.d/default.conf` | API reverse proxy, WebSocket proxy, static 리소스 및 media 파일 서빙 설정 |

## 4. AI/STT 비동기 파이프라인 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 비동기 회의록 API 컨트롤러 | `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java` | `POST /minutes/async`, `POST /minutes/async/upload`, `GET /status/{jobId}` 엔드포인트 구현 |
| 파이프라인 서비스 인터페이스 | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineService.java` | 비동기 작업의 시작, 조회, poll 동작을 정의한 계약(Contract) |
| 파이프라인 실제 구현체 | `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java` | 작업 생성부터 STT submit/poll, AI submit/poll, 그리고 최종 성공 및 실패 처리를 총괄 |
| 비동기 작업 Entity | `backend/src/main/java/meetings/minutes/entity/MinutesAsyncJob.java` | 전체 job 상태, STT 상태, AI 상태, externalJobId, 다음 polling 시각(nextPollAt) 저장 |
| 비동기 작업 상태 정의 | `backend/src/main/java/meetings/minutes/entity/MinutesAsyncJobStatus.java` | PENDING, RUNNING, SUCCEEDED, FAILED 등 생명주기 상태 정의 |
| 비동기 작업 Repository | `backend/src/main/java/meetings/minutes/repository/MinutesAsyncJobRepository.java` | polling이 필요한 대상이나 중단된 pending 상태의 복구 대상 조회 쿼리 |
| Polling scheduler | `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java` | `nextPollAt`을 기준으로 대기 중인 작업을 polling하며, 응답 없는 PENDING job을 복구 |

## 5. STT 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| STT API 컨트롤러 | `backend/src/main/java/meetings/stt/controller/SttController.java` | 세션을 기준으로 STT 변환을 요청하거나 상태를 조회하는 API |
| STT 서비스 핵심 로직 | `backend/src/main/java/meetings/stt/service/SttServiceImpl.java` | 오디오 파일을 조회하고 STT를 호출하며, 완료된 결과를 저장 및 교체하는 역할 |
| 동기 STT client 인터페이스 | `backend/src/main/java/meetings/stt/client/SttClient.java` | 동기 방식의 외부 STT 연동 계약 |
| 비동기 STT client 인터페이스 | `backend/src/main/java/meetings/stt/client/SttAsyncClient.java` | submit 및 poll 방식으로 동작하는 비동기 STT 연동 계약 |
| Weble 동기 STT client | `backend/src/main/java/meetings/stt/client/weble/WebleSttClient.java` | 외부 STT provider 연동을 위한 동기 adapter 구현체 |
| Weble 비동기 STT client | `backend/src/main/java/meetings/stt/client/weble/WebleSttAsyncClient.java` | 외부 STT provider 연동을 위한 비동기 adapter 구현체 |
| 실시간 STT 권한 API | `backend/src/main/java/meetings/stt/externalgrant/controller/ExternalSttGrantController.java` | 실시간 연결을 위한 권한(grant) 토큰 발급 및 검증 API |
| 실시간 STT 권한 서비스 | `backend/src/main/java/meetings/stt/externalgrant/ExternalSttGrantServiceImpl.java` | 요청 세션에 대한 권한을 검증하고 실제 토큰을 발급/확인하는 서비스 |
| STT HTTP 통신 설정 | `backend/src/main/java/meetings/stt/config/SttConfig.java` | 장시간이 소요될 수 있는 STT 호출에 대비한 RestTemplate timeout 설정 |

## 6. AI provider 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| AI 서비스 핵심 로직 | `backend/src/main/java/meetings/minutes/service/MinutesAiServiceImpl.java` | 설정된 활성 vendor 정보를 읽어 적절한 AI client로 요청을 라우팅 |
| 동기 AI client 인터페이스 | `backend/src/main/java/meetings/minutes/client/MinutesClient.java` | 동기 방식의 AI 회의록 생성 연동 계약 |
| 비동기 AI client 인터페이스 | `backend/src/main/java/meetings/minutes/client/MinutesAsyncClient.java` | submit 및 poll 방식으로 동작하는 AI 연동 계약 |
| Google/Gemini client | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexClient.java` | Google/Gemini 계열 provider 연동 adapter |
| Google 비동기 wrapper | `backend/src/main/java/meetings/minutes/client/strategy/GoogleVertexAsyncClient.java` | ThreadPool과 Future를 기반으로 구성한 AI 비동기 처리 adapter |
| Ollama 호환 client | `backend/src/main/java/meetings/minutes/client/strategy/OllamaOpenAiCompatibleClient.java` | OpenAI-compatible API 스펙을 이용해 Ollama에 chat completions 요청 전송 |
| AI 응답 파서 | `backend/src/main/java/meetings/minutes/client/util/AiResponseParser.java` | 단순 텍스트 형태의 AI 응답을 구조화된 회의록 객체로 변환 |
| Provider 에러 분류기 | `backend/src/main/java/meetings/minutes/client/error/` | provider 연동 시 발생한 에러를 사용자 안내 메시지와 개발자용 상세 로그로 분리 |
| Vendor 설정 서비스 | `backend/src/main/java/meetings/minutes/service/VendorConfigServiceImpl.java` | 데이터베이스에서 활성 vendor 설정을 읽어오고 관리하는 서비스 |
| 관리자용 Vendor API | `backend/src/main/java/meetings/admin/minutes/controller/AdminVendorConfigController.java` | 관리자 콘솔에서 vendor 설정을 생성, 조회, 수정하고 활성화하는 API |

## 7. 회의록 및 문서 생성 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 회의록 컨트롤러 | `backend/src/main/java/meetings/minutes/controller/MinutesController.java` | 회의록의 생성, 단건 조회, 내용 수정, 문서 파일 다운로드 및 이메일 발송 처리 |
| 회의록 도메인 서비스 | `backend/src/main/java/meetings/minutes/service/MinutesServiceImpl.java` | 회의록 객체의 생성, 조회, 수정, 삭제를 다루는 핵심 도메인 로직 |
| 회의록 데이터 영속화 | `backend/src/main/java/meetings/minutes/service/MinutesPersistenceService.java` | 파싱된 AI 결과물을 실제 minutes 데이터베이스 entity로 저장 |
| Prompt 구성 서비스 | `backend/src/main/java/meetings/minutes/service/MinutesPromptService.java` | AI에게 전달할 시스템 프롬프트 및 사용자 프롬프트 텍스트를 조립 |
| 문서 처리 서비스 | `backend/src/main/java/meetings/minutes/service/MinutesDocumentServiceImpl.java` | 회의록을 바탕으로 PDF, DOCX, HWP, TXT 등 최종 문서를 생성하고 조회 |
| 이메일 발송 서비스 | `backend/src/main/java/meetings/minutes/service/MinutesDocumentEmailServiceImpl.java` | 생성된 회의록 문서를 지정한 수신자에게 이메일 첨부파일로 발송 |
| 문서 데이터 컨텍스트 조립 | `backend/src/main/java/meetings/minutes/service/document/MinutesDocumentContextAssembler.java` | 문서 변환 엔진에 전달할 템플릿 변수와 데이터를 렌더링 가능한 형태로 조립 |
| PDF 렌더러 구현체 | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesPdfRenderer.java` | HTML 기반 PDF 변환 로직 (OpenHTMLToPDF 등 활용) |
| DOCX 렌더러 구현체 | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesDocxRenderer.java` | Apache POI 기반 DOCX 파일 생성 로직 |
| HWP 렌더러 구현체 | `backend/src/main/java/meetings/minutes/service/document/renderer/MinutesHwpRenderer.java` | hwplib 기반 HWP 문서 생성 로직 |
| 레이아웃 규격서 | `backend/src/main/resources/layout/minutes-layout-contract.v1.json` | 최종 문서 렌더링에 사용되는 디자인 레이아웃 및 규격 정의 |

## 8. 사용자 React 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 애플리케이션 진입점 | `react/index.tsx` | 사용자용 React 앱의 최상위 진입점 |
| 라우팅 설정 | `react/routes/AppRoutes.tsx` | 사용자 페이지 전체 화면 경로 정의 |
| API 환경 설정 | `react/config/environment.ts` | 개발 환경 및 운영 환경에 따른 API base URL 구성 |
| Axios 기본 인스턴스 | `react/api/axiosInstance.ts` | 인증 헤더 주입, 토큰 갱신 로직, 401 Unauthorized 에러 공통 처리 |
| 모듈형 API 통합 | `react/api/controller.ts` | 도메인별 API 통신 모듈들을 하나로 취합 |
| 회의 프로세스 Hook | `react/hooks/useMeetingProcess.ts` | 파일 선택, 녹음 완료 처리, 템플릿 지정 및 비동기 업로드 시작 로직 캡슐화 |
| 회의 API 연동 모듈 | `react/api/modules/meetings.ts` | `/minutes`, `/sessions`, `/minutes/async` 엔드포인트 연동 |
| STT API 연동 모듈 | `react/api/modules/stt.ts` | STT convert, status 조회, grant 발급 API 연동 |
| 비동기 생성 진행 화면 | `react/pages/meeting/GeneratingPage.tsx` | job 상태를 화면에서 polling하며, 완료 시 결과물 미리보기 화면으로 자동 전환 |
| 템플릿 선택 화면 | `react/pages/meeting/TemplateSelectionPage.tsx` | 사용자에게 템플릿을 선택받고 비동기 처리(async processing)를 시작하는 화면 |
| 회의록 내용 수정 | `react/pages/meetings/MeetingEditPage.tsx` | AI가 생성한 회의록 텍스트를 사용자가 직접 수정하는 화면 |
| 과거 기록 및 문서 목록 | `react/pages/records/` | 완료된 회의 세션, 업로드된 오디오, 변환된 문서의 전체 기록을 보여주는 화면 |
| 문서 액션 공통 Hook | `react/hooks/useMinutesDocumentActions.ts` | 다운로드 요청이나 이메일 발송 등 문서 관련 공통 사용자 액션 제어 |
| E2E 테스트 코드 | `react/e2e/` | 사용자의 핵심 흐름(인증, 생성, 조회)에 대한 contract 및 visual 검증 |

## 9. 관리자 React 코드

| 기능 | 파일 | 설명 |
|---|---|---|
| 애플리케이션 진입점 | `admin-react/index.tsx` | 관리자용 React 앱의 최상위 진입점 |
| 라우팅 설정 | `admin-react/routes/AppRoutes.tsx` | 관리자 페이지 전체 화면 경로 정의 |
| 전용 레이아웃 | `admin-react/layout/AdminLayout.tsx` | GNB/LNB 등 관리자 전용 UI 레이아웃 컨테이너 |
| Axios 인스턴스 (관리자용) | `admin-react/api/axiosInstance.ts` | 관리자 권한 전용 API 헤더 및 에러 처리 |
| 통합 Admin API 모듈 | `admin-react/api/modules/admin.ts` | 주문, 상품, 전체 회원, vendor 설정, 공지, 문의 등 관리자용 API 연동 통합 |
| 핵심 대시보드 화면 | `admin-react/pages/dashboard/DashboardPage.tsx` | 전체 시스템 현황을 한눈에 보여주는 메인 대시보드 |
| 사용자 목록 관리 | `admin-react/pages/users/UsersPage.tsx` | 가입된 전체 사용자 데이터 조회 및 제어 |
| 크레딧 현황 관리 | `admin-react/pages/credits/CreditsPage.tsx` | 사용자별 보유 크레딧 및 지갑 상태 조회 |
| 주문 내역 관리 | `admin-react/pages/orders/OrdersPage.tsx` | 전체 결제 및 주문 내역 트래킹 |
| 상품 메타데이터 관리 | `admin-react/pages/products/ProductsPage.tsx` | 결제 가능한 크레딧 상품 등의 메타데이터 관리 |
| Vendor 설정 제어 | `admin-react/pages/vendors/VendorManagementPage.tsx` | 연결할 AI 및 STT vendor 설정을 변경하고 활성화하는 관리 페이지 |
| 고객 문의 관리 | `admin-react/pages/support-inquiries/SupportInquiriesPage.tsx` | 사용자 문의 접수 확인 및 답변 처리 |
| 전체 공지사항 관리 | `admin-react/pages/notices/NoticesPage.tsx` | 플랫폼 전체 공지사항 작성 및 노출 관리 |
| E2E 테스트 코드 | `admin-react/e2e/` | 관리자 워크플로우 구성 및 visual 테스트 검증 코드 |

## 10. 테스트 코드 위치

| 영역 | 위치 | 특징 |
|---|---|---|
| Backend 단위 및 통합 테스트 | `backend/src/test/java/meetings/` | accounts, admin, minutes, stt, wallet, payment, storage 등 도메인별 단위 로직 검증 |
| Backend E2E 테스트 | `backend/src/test/java/meetings/e2e/` | 실제 HTTP 요청을 쏘며 인증부터 STT, 회의록 생성까지 전체 flow가 뚫려 있는지 통합 검증 |
| 사용자용 Frontend E2E | `react/e2e/` | 로그인, 회의 생성, 문서 조회 및 세션 복구 플로우를 아우르는 사용자 측 UI contract 테스트 |
| 관리자용 Frontend E2E | `admin-react/e2e/` | 관리자 페이지의 라우팅 구조, 동적 데이터 표출, 워크플로우 및 시각적(visual) 회귀 검증 |

## 11. 코드 리뷰에서 강조할 구현 장점

첫째, `MinutesAsyncPipelineServiceImpl` 클래스는 실행 시간이 긴 작업을 세밀한 단계별 상태로 쪼개어 데이터베이스에 저장합니다. STT submit, STT poll, AI submit, AI poll, 그리고 이메일 및 문서 생성 후처리까지 이어지는 과정에서, 정확히 어느 지점에서 예외나 실패가 발생했는지 추적할 수 있도록 견고하게 설계했습니다.

둘째, `MinutesAsyncPollingScheduler`는 `nextPollAt` 시각을 기준으로 현재 폴링해야 할 작업만을 효율적으로 조회합니다. 더불어, 모종의 이유로 시스템에 갇혀(stuck) 있는 PENDING 상태의 job을 감지하고 스스로 복구하는 흐름까지 내장했습니다. 또한 단일 스케줄러 루프 안에서 특정 job 하나에 예외가 터지더라도, 전체 polling 동작이 멈추지 않도록 개별 try-catch 블록으로 격리한 점은 실무 환경의 장애를 고려한 방어적 설계입니다.

셋째, `OllamaOpenAiCompatibleClient` 구현체는 우리의 핵심 도메인 로직이 외부 AI provider가 요구하는 특정 wire format(통신 규격)에 강하게 결합되지 않도록 adapter 역할을 훌륭히 수행합니다. 내부적으로 범용적인 OpenAI-compatible 요청 형식에 맞춰 모델명, temperature, max_tokens, response_format 등을 조립하며, AI의 응답 텍스트를 구조화하는 파싱 로직은 별도의 유틸리티 객체에 위임하여 책임을 단일화했습니다.

넷째, 문서 생성 기능에서는 PDF, DOCX, HWP 등 포맷별 renderer를 완전히 분리 구현했습니다. 하나의 원본 회의록 데이터를 바탕으로 다양한 포맷의 문서를 만들어내는 책임을 각각의 renderer 계층에 나누어 부여함으로써, 향후 새로운 문서 포맷이 추가되더라도 기존 코드를 건드리지 않고 확장이 가능하도록 개방-폐쇄 원칙(OCP)을 준수했습니다.

다섯째, 사용자가 직접 사용하는 React SPA와 사내 운영자가 사용하는 관리자용 React SPA를 아예 분리했습니다. 사용자용 서비스는 회의록의 본질인 생성, 편집, 다운로드에 핵심 경험을 집중시킨 반면, 관리자용 서비스는 사용자 상태 제어, 주문, 크레딧 제어, 공지사항 관리 등 운영 데이터 통제에만 초점을 맞추도록 명확한 책임 분리를 달성했습니다.

여섯째, Docker Compose 환경에서 동일한 하나의 백엔드 이미지를 띄울 때 환경 변수를 주입하여 `api`, `worker`, `scheduler`, `migrate` 등 서로 다른 역할(Role)을 부여했습니다. 이는 단일 코드베이스를 유지하면서도 시스템이 운영 환경에서 트래픽을 처리하는 프로세스와 주기적인 백그라운드 작업을 담당하는 프로세스로 완벽하게 격리될 수 있음을 보여주는, 철저한 운영 관점의 아키텍처 설계 의도가 담겨 있습니다.
