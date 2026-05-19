# Meeting Flow 면접 3분 설명 스크립트

## 1. 30초 소개

Meeting Flow는 회의 음성을 업로드하거나 녹음한 뒤, STT 변환과 AI 회의록 생성을 거쳐 PDF/DOCX/HWP 문서 다운로드와 이메일 발송까지 제공하는 AI 회의록 자동화 플랫폼입니다. 사용자 화면뿐 아니라 관리자 화면도 구현해서 사용자, 주문, 크레딧, 상품, 문의, 공지, AI/STT vendor 설정까지 운영할 수 있게 만들었습니다.

제가 맡은 핵심은 백엔드 API, STT/AI 비동기 파이프라인, 사용자 React, 관리자 React, Docker Compose/NGINX 실행 구조를 하나의 서비스로 연결한 것입니다.

## 2. 1분 구조 설명

전체 구조는 사용자 React, 관리자 React, Spring Boot 백엔드, MySQL, Redis, NGINX, 외부 STT/AI provider로 구성됩니다.

NGINX는 `/`를 사용자 앱, `/admin`을 관리자 앱, `/api`를 Spring API, `/ws`를 WebSocket, `/media`를 업로드 파일 경로로 라우팅합니다.

백엔드는 같은 Spring Boot 애플리케이션을 `APP_MODE`로 나누어 실행합니다. `api` 모드는 REST API와 WebSocket을 처리하고, `scheduler` 모드는 STT/AI polling과 주기 작업을 담당합니다. `worker`와 `migrate` 모드도 분리해 하나의 코드베이스를 역할별 프로세스로 실행할 수 있게 구성했습니다.

회의록 생성은 동기 요청으로 오래 붙잡지 않고, `POST /api/v1/minutes/async/upload`에서 `jobId`를 바로 반환합니다. 이후 scheduler가 STT provider에 submit/poll을 수행하고, STT가 끝나면 AI provider에 회의록 생성을 요청합니다. 결과가 완료되면 DB에 회의록을 저장하고 프론트는 status API를 polling해 완료 화면으로 이동합니다.

## 3. 1분 기술 깊이 설명

이 프로젝트에서 가장 신경 쓴 부분은 장시간 작업을 안정적으로 관리하는 구조입니다. STT와 AI는 응답 시간이 길고 실패 가능성이 있기 때문에, 단일 HTTP 요청에서 모두 처리하지 않았습니다. `MinutesAsyncJob`에 전체 상태, STT 상태, AI 상태, external job id, 다음 polling 시각, 실패 메시지를 저장하고, `MinutesAsyncPollingScheduler`가 처리할 작업만 주기적으로 조회합니다.

또 provider 의존성을 domain service에 직접 넣지 않았습니다. STT는 `SttClient`, `SttAsyncClient`로 분리했고, AI는 `MinutesClient`, `MinutesAsyncClient`와 provider별 adapter로 나눴습니다. Ollama는 OpenAI-compatible chat completions 형식의 adapter로 처리했고, Google/Gemini 계열 provider도 별도 strategy로 분리했습니다. 덕분에 provider를 바꾸더라도 회의록 도메인 로직의 변경 범위를 줄일 수 있습니다.

문서 생성도 별도 renderer 계층으로 분리했습니다. 회의록 데이터를 PDF, DOCX, HWP, TXT로 변환할 수 있고, 문서 생성 후 이메일 발송까지 연결했습니다. 단순히 AI 결과를 화면에 보여주는 수준이 아니라 실제 서비스에서 필요한 후처리까지 구현했습니다.

## 4. 30초 장점 정리

이 프로젝트로 보여줄 수 있는 제 강점은 세 가지입니다.

첫째, 단일 기능이 아니라 사용자 서비스, 관리자 운영, AI 처리, 문서 생성, 결제/크레딧, 배포 구조를 연결하는 end-to-end 구현력입니다.

둘째, STT/AI처럼 시간이 오래 걸리는 작업을 job, scheduler, polling, 상태 저장 구조로 안정화한 백엔드 설계 역량입니다.

셋째, Docker Compose와 NGINX로 여러 서비스를 재현 가능한 환경으로 묶고, 실제 운영에 가까운 라우팅과 실행 모드를 구성한 점입니다.

## 5. 면접 질문별 짧은 답변

### Q. 이 프로젝트에서 가장 어려웠던 부분은 무엇인가요?

가장 어려웠던 부분은 STT와 AI 생성처럼 오래 걸리고 실패 가능성이 있는 작업을 사용자 경험을 해치지 않으면서 처리하는 것이었습니다. 그래서 요청 즉시 결과를 기다리게 하지 않고, jobId를 반환한 뒤 scheduler가 STT/AI 상태를 polling하는 구조로 바꿨습니다. 상태를 STT 단계와 AI 단계로 나누어 저장했기 때문에 실패 지점도 추적할 수 있습니다.

### Q. 왜 API, worker, scheduler를 분리했나요?

API 서버는 사용자 요청에 빠르게 응답해야 하고, scheduler는 주기적으로 외부 provider 상태를 확인해야 합니다. 이 책임이 섞이면 API 성능이나 운영 안정성에 영향을 줄 수 있어서 `APP_MODE`로 실행 역할을 분리했습니다. 같은 Spring Boot 코드베이스를 사용하지만 실행 책임을 나눠 운영에 가까운 구조를 만들었습니다.

### Q. Ollama는 어떤 역할인가요?

Ollama는 STT 엔진이 아니라 로컬 LLM 또는 OpenAI-compatible API adapter로 사용했습니다. STT는 음성을 텍스트로 바꾸는 영역이고, Ollama/LLM은 STT 결과를 회의록 형식으로 요약·구조화하는 후처리 영역입니다. 이 역할을 분리해서 설명하는 것이 중요하다고 봤습니다.

### Q. 이 프로젝트의 백엔드 설계 장점은 무엇인가요?

외부 STT/AI provider 호출을 adapter로 분리했고, 장시간 작업을 async job과 scheduler polling으로 관리했습니다. 또한 document renderer, wallet/payment, admin API를 도메인별 패키지로 나누어 각 기능의 책임을 분리했습니다. 코드가 많지만 핵심 흐름은 controller → service → repository/provider adapter로 읽을 수 있게 구성했습니다.

### Q. 공개 저장소로 올릴 때 무엇을 제거해야 하나요?

실제 `.env`, JWT secret, DB password, vendor endpoint/API key, 실제 음성 파일, 실제 transcript, 로그, build 산출물, `.gradle`, `bin`, `node_modules`, 내부 도메인과 IP는 제거해야 합니다. 공개용에는 `.env.example`, `docker-compose.example.yml`, sanitized NGINX 설정, mock 또는 example 설정만 남기는 것이 안전합니다.

## 6. 이력서 한 줄

Spring Boot와 React를 기반으로 회의 녹음, STT 변환, AI 회의록 생성, 문서 다운로드/이메일 발송, 결제/크레딧, 관리자 운영 콘솔, Docker Compose/NGINX 실행 환경을 포함한 AI 회의록 자동화 플랫폼을 end-to-end로 구현했습니다.
