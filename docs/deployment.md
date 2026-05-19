# Deployment

## Compose 예제의 목적

`docker-compose.example.yml`은 실제 운영 파일이 아니라, 포트폴리오에서 운영 구조를 설명하기 위한 샘플입니다. 핵심은 Spring Boot 애플리케이션을 `api`, `worker`, `scheduler`, `migrate`로 나누고, MySQL/Redis/Nginx와 함께 하나의 네트워크로 묶는 구조입니다.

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

외부 STT 서비스가 별도로 있을 때는 Host Nginx가 `/ai`, `/v2/ai/realtimestt`, `/v2/ai/batchstt`를 해당 서비스로 프록시합니다. 애플리케이션 요청은 Docker Nginx로 전달됩니다.

## 환경 변수

- 루트 `.env.example`: Compose 레벨의 포트, 네트워크, DB, 공개 URL 예시
- `backend/.env.example`: Spring Boot가 사용하는 SMTP, JWT, STT grant, URL 예시

실제 배포에서는 두 파일을 복사해 `.env`로 만들고, 비밀값은 저장소 밖에서 관리해야 합니다.

## 검증 명령

```bash
docker compose -f docker-compose.example.yml config
```

```bash
cd backend && ./gradlew test
```

```bash
cd react && npm ci && npm run build
cd admin-react && npm ci && npm run build
```
