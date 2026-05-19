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
  docker-compose.example.yml       # MySQL, Redis, API, worker, scheduler, frontend, admin, nginx
  nginx/conf.d/default.conf         # /, /admin, /api, /ws, /media routing
  backend/                          # Spring Boot API/worker/scheduler
  react/                            # 사용자 React SPA
  admin-react/                      # 관리자 React SPA
  docs/                             # 기존 아키텍처/배포 문서
```

## 6. 구조를 읽는 순서

1. `docker-compose.example.yml`에서 서비스 단위와 실행 모드를 먼저 봅니다.
2. `nginx/conf.d/default.conf`에서 외부 요청이 어디로 라우팅되는지 봅니다.
3. `backend/src/main/java/meetings/minutes/controller/MinutesAsyncController.java`에서 사용자 요청 진입점을 봅니다.
4. `backend/src/main/java/meetings/minutes/service/MinutesAsyncPipelineServiceImpl.java`에서 STT → AI → 저장 흐름을 봅니다.
5. `backend/src/main/java/meetings/minutes/scheduler/MinutesAsyncPollingScheduler.java`에서 장시간 작업 polling 구조를 봅니다.
6. `react/hooks/useMeetingProcess.ts`와 `react/pages/meeting/GeneratingPage.tsx`에서 프론트가 jobId를 받아 polling하는 방식을 봅니다.
7. `admin-react/api/modules/admin.ts`와 관리자 pages에서 운영 콘솔 기능을 봅니다.
