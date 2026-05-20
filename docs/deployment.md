# Deployment

## Compose 예제의 목적

이 저장소에 포함된 `docker-compose.example.yml` 파일은 실제 서비스 운영을 위해 그대로 사용하는 파일이 아닙니다. 포트폴리오 차원에서 시스템의 전반적인 운영 구조를 명확하게 설명하기 위해 작성된 샘플입니다. 여기서 보여주고자 하는 핵심은 단일 Spring Boot 애플리케이션 코드를 `api`, `worker`, `scheduler`, `migrate` 등 각각의 역할에 맞춰 컨테이너로 분리하고, 이를 MySQL, Redis, Nginx와 함께 하나의 독립적인 네트워크로 묶어낸 아키텍처 설계입니다.

## 요청 흐름

```text
Browser
  -> Host Nginx
    -> Docker Nginx
      -> React static files
      -> Admin React static files
      -> Spring API
      -> WebSocket
      -> Media files
```

시스템 외부에 STT를 전담하는 별도의 서비스 인스턴스가 존재할 경우, 최상단의 Host Nginx가 `/ai`, `/v2/ai/realtimestt`, `/v2/ai/batchstt` 등의 경로로 들어오는 트래픽을 해당 외부 서비스로 직접 프록시(proxy)합니다. 그 외의 애플리케이션 관련 요청은 모두 내부의 Docker Nginx로 안전하게 전달되어 처리됩니다.

## 환경 변수

- 최상위 디렉토리의 `.env.example`: Compose 구동 레벨에서 필요한 포트 번호, 네트워크 구성, DB 연결 정보, 공개 도메인 URL 등의 예시를 담고 있습니다.
- `backend/.env.example`: Spring Boot 애플리케이션 구동에 필수적인 SMTP 메일 서버 설정, JWT 시크릿 키, STT 연동을 위한 grant 정보, API URL 등의 예시를 담고 있습니다.

실제로 서비스를 배포할 때는 이 예제 파일들을 복사하여 실제 값이 채워진 `.env` 파일로 만들어서 사용해야 하며, 모든 비밀값(secret)들은 반드시 Git 저장소가 아닌 외부의 안전한 시크릿 매니저나 환경 변수 주입을 통해 관리되어야 합니다.

## 검증 명령

배포 환경 구성 시 아래 명령어들을 통해 정상 구동 여부를 사전에 검증할 수 있습니다.

```bash
# Docker Compose 설정 파일의 문법 및 유효성 검사
docker compose -f docker-compose.example.yml config
```

```bash
# 백엔드 단위 테스트 및 통합 테스트 수행
cd backend && ./gradlew test
```

```bash
# 사용자용 및 관리자용 React 프론트엔드 빌드 검증
cd react && npm ci && npm run build
cd admin-react && npm ci && npm run build
```
