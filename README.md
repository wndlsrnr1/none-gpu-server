# Meeting Flow

회의 녹음, STT 변환, AI 회의록 생성, 문서 다운로드, 관리자 운영 콘솔을 하나의 흐름으로 묶은 회의록 자동화 서비스입니다.

Live Demo: 준비 중

## 주요 기능

- 회의 세션 생성, 녹음 업로드, 실시간/비동기 STT 처리
- AI 기반 회의록 초안 생성과 사용자 편집
- 회의록 템플릿, 로고, 사용자 정의 섹션 관리
- PDF/DOCX 다운로드와 이메일 발송 흐름
- 크레딧, 주문, 사용자, 문의 관리를 위한 관리자 콘솔
- API 서버, 작업 worker, scheduler를 분리한 백엔드 실행 구조

## 기술 스택

- Frontend: React 19, Vite, TypeScript, TanStack Query, Playwright
- Admin: React 19, Vite, TypeScript, Recharts
- Backend: Spring Boot 3, Java 17, JPA, Flyway, MySQL, Redis
- Infra: Docker Compose, Docker Nginx, Host Nginx, WebSocket proxy

## 운영 구조

```mermaid
flowchart LR
    user["User Browser"] --> host["Host Nginx\nTLS, domain routing"]
    host --> docker["Docker Nginx\nstatic, API, WebSocket, media"]
    docker --> frontend["React SPA"]
    docker --> admin["Admin SPA"]
    docker --> api["Spring API"]
    api --> mysql["MySQL"]
    api --> redis["Redis"]
    api --> worker["Async Worker"]
    api --> scheduler["Scheduler"]
    host --> stt["External STT Services"]
```

`docker-compose.example.yml`은 실제 운영 값을 담은 파일이 아니라, 서비스를 어떤 단위로 묶었는지 보여주는 포트폴리오용 예제입니다. 실제 배포에서는 `.env.example`과 `backend/.env.example`을 복사한 뒤 비밀값을 별도로 주입해야 합니다.

## 빠른 확인

```bash
docker compose -f docker-compose.example.yml config

cd backend
./gradlew test

cd ../react
npm ci
npm run build

cd ../admin-react
npm ci
npm run build
```

## 문서

- [아키텍처](docs/architecture.md)
- [배포 구조](docs/deployment.md)
- [Host Nginx 예제](docs/nginx-host.example.conf)

## 공개 저장소 기준

이 저장소에는 실제 운영 도메인, 인증서 경로, DB 데이터, 업로드 파일, `.env`, 빌드 산출물, 개인 작업 로그를 포함하지 않습니다. 공개 파일은 소스 코드와 설명용 Compose/Nginx 샘플 중심으로 구성되어 있습니다.
