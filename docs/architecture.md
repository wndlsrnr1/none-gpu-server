# Meeting Flow 아키텍처 다이어그램

![Meeting Flow architecture](assets/architecture.png)

## 1. 전체 시스템 구조

```mermaid
flowchart TB
    subgraph Client["Client Layer"]
        user["User Browser\nReact SPA"]
        admin["Admin Browser\nAdmin React SPA"]
    end

    subgraph Edge["Edge / Routing"]
        nginx["NGINX\n- static SPA serving\n- API reverse proxy\n- WebSocket proxy\n- media serving"]
    end

    subgraph App["Application Layer"]
        api["Spring Boot API\nAPP_MODE=api"]
        worker["Spring Boot Worker\nAPP_MODE=worker"]
        scheduler["Spring Boot Scheduler\nAPP_MODE=scheduler"]
    end

    subgraph Frontend["Frontend Builds"]
        fdist["react/dist\nUser SPA"]
        adist["admin-react/dist\nAdmin SPA"]
    end

    subgraph Storage["Data / Storage"]
        mysql[("MySQL\nDomain data, async jobs")]
        redis[("Redis\ntoken blacklist / cache")]
        media["uploaded_media volume\naudio, generated files"]
    end

    subgraph Provider["External / AI Provider Layer"]
        stt["STT Provider\nasync submit / poll"]
        ai["AI Minutes Provider\nGemini / Ollama-compatible"]
    end

    user --> nginx
    admin --> nginx

    nginx -->|/| fdist
    nginx -->|/admin| adist
    nginx -->|/api| api
    nginx -->|/ws| api
    nginx -->|/media| media

    api --> mysql
    api --> redis
    api --> media
    worker --> mysql
    worker --> redis
    scheduler --> mysql
    scheduler --> redis

    scheduler --> stt
    scheduler --> ai
    api --> stt
    api --> ai
```

## 2. 회의록 생성 시퀀스

```mermaid
sequenceDiagram
    participant User as User React
    participant Nginx as NGINX
    participant API as Spring API
    participant DB as MySQL
    participant Scheduler as Scheduler
    participant STT as STT Provider
    participant AI as AI Provider
    participant Doc as Document Renderer

    User->>Nginx: 회의 음성 업로드
    Nginx->>API: POST /api/v1/minutes/async/upload
    API->>DB: Session, File, MinutesAsyncJob 생성
    API-->>User: 202 Accepted, jobId 반환

    API->>STT: STT async submit
    STT-->>API: externalJobId 반환
    API->>DB: externalJobId, RUNNING 저장

    loop Scheduler polling
        Scheduler->>DB: nextPollAt <= now 작업 조회
        Scheduler->>STT: STT async poll
        STT-->>Scheduler: PROCESSING 또는 COMPLETED
    end

    Scheduler->>DB: STT 결과 저장
    Scheduler->>AI: AI 회의록 생성 submit

    loop AI polling
        Scheduler->>AI: AI job poll
        AI-->>Scheduler: PROCESSING 또는 COMPLETED
    end

    Scheduler->>DB: Minutes 저장, job SUCCEEDED
    Scheduler->>Doc: PDF/DOCX/HWP/TXT 생성 요청 가능
    User->>Nginx: GET /api/v1/minutes/async/status/{jobId}
    Nginx->>API: 상태 조회
    API-->>User: minutesId, result 반환
```

## 3. 백엔드 실행 모드 구조

```mermaid
flowchart LR
    jar["meetings.jar\nSpring Boot app"] --> mode{"APP_MODE"}

    mode -->|api| api["API Mode\nREST API / WebSocket / Swagger / Actuator"]
    mode -->|worker| worker["Worker Mode\n비동기 작업 전용\nHTTP server disabled"]
    mode -->|scheduler| scheduler["Scheduler Mode\n@Scheduled polling / retention / billing\nHTTP server disabled"]
    mode -->|migrate| migrate["Migrate Mode\nDB migration only\nHTTP server disabled"]

    api --> controllers["Controllers\n/api/v1/**"]
    scheduler --> polling["MinutesAsyncPollingScheduler"]
    worker --> async["Async processing boundary"]
    migrate --> db["Flyway / schema migration"]
```

## 4. NGINX 라우팅 구조

```mermaid
flowchart TB
    client["Browser"] --> nginx["NGINX :80"]

    nginx -->|GET /| frontend["/usr/share/nginx/html/frontend/index.html"]
    nginx -->|GET /admin/| admin["/usr/share/nginx/html/admin/index.html"]
    nginx -->|/api/**| api["Spring API api:8080"]
    nginx -->|/swagger-ui/**| swagger["SpringDoc Swagger UI"]
    nginx -->|/v3/api-docs| openapi["OpenAPI JSON"]
    nginx -->|/actuator/**| actuator["Spring Actuator"]
    nginx -->|/ws/**| websocket["WebSocket proxy to Spring"]
    nginx -->|/media/**| media["uploaded_media volume"]
    nginx -->|/health| health["NGINX health response"]
```

## 5. 프로젝트 구조 요약

```text
meeting/
  docker-compose.example.yml       # MySQL, Redis, API, worker, scheduler, frontend, admin, nginx 설정
  nginx/conf.d/default.conf         # /, /admin, /api, /ws, /media에 대한 routing 설정
  backend/                          # Spring Boot 애플리케이션의 API, worker, scheduler 소스 코드
  react/                            # 사용자를 위한 React SPA 소스 코드
  admin-react/                      # 관리자를 위한 React SPA 소스 코드
  docs/                             # 아키텍처 및 배포에 관한 문서 모음
```

## 6. 구조를 읽는 순서

1. `docker-compose.example.yml` 파일에서 전체 서비스의 구성 단위와 각 서비스의 실행 모드를 먼저 확인합니다.
2. `nginx/conf.d/default.conf` 파일에서 외부에서 들어오는 요청이 각각 어떤 서비스로 라우팅되는지 확인합니다.
3. `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java`에서 사용자의 API 요청이 처음으로 처리되는 진입점을 확인합니다.
4. `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java`에서 STT 변환 후 AI 회의록 생성으로 이어지는 파이프라인과 저장 흐름을 확인합니다.
5. `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java`에서 처리 시간이 긴 작업을 추적하기 위한 주기적인 polling 구조를 확인합니다.
6. `react/hooks/useMeetingProcess.ts` 파일과 `react/pages/meeting/GeneratingPage.tsx`에서 프론트엔드가 발급받은 `jobId`를 이용해 작업 진행 상태를 어떻게 polling하는지 확인합니다.
7. `admin-react/api/modules/admin.ts` 파일과 관리자용 페이지(`pages`) 코드에서 운영 콘솔의 실제 기능 구현을 확인합니다.
