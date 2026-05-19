# Meeting Flow 실행 명령

## 1. 사전 요구사항

- Java 17
- Node.js 20 계열
- Docker / Docker Compose
- npm

## 2. 전체 서비스 Docker Compose 실행

```bash
cd meeting

# compose 설정 검증
docker compose -f docker-compose.example.yml config

# 전체 서비스 빌드 및 실행
docker compose -f docker-compose.example.yml up --build
```

실행 후 확인합니다.

```bash
# NGINX health
curl http://localhost:9000/health

# Spring actuator health through NGINX
curl http://localhost:9000/actuator/health

# Swagger UI
open http://localhost:9000/swagger-ui/index.html

# User web
open http://localhost:9000

# Admin web
open http://localhost:9000/admin/
```

## 3. 환경변수 준비

공개 저장소에서는 실제 secret을 넣지 않습니다. 예제 파일만 복사해서 로컬에서 채웁니다.

```bash
cd meeting
cp .env.example .env
cp backend/.env.example backend/.env
```

주의할 값입니다.

```env
MYSQL_ROOT_PASSWORD=change-me-root
MYSQL_DATABASE=meetings
MYSQL_USER=meetings
MYSQL_PASSWORD=change-me

EXTERNAL_STT_TOKEN_SECRET=
EXTERNAL_STT_INTROSPECTION_SECRET=
JWT_SECRET=
SPRING_MAIL_USERNAME=
SPRING_MAIL_PASSWORD=
```

실제 배포에서는 `change-me`, 빈 secret, 실제 vendor endpoint, 실제 운영 DB 계정이 Git에 포함되면 안 됩니다.

## 4. 백엔드 단독 실행

```bash
cd meeting/backend

# 테스트
./gradlew clean test

# API 모드 실행
APP_MODE=api ./gradlew bootRun

# Scheduler 모드 실행
APP_MODE=scheduler ./gradlew bootRun

# Worker 모드 실행
APP_MODE=worker ./gradlew bootRun
```

API 모드 기본 확인:

```bash
curl http://localhost:8080/actuator/health
open http://localhost:8080/swagger-ui/index.html
```

## 5. 사용자 Frontend 실행

```bash
cd meeting/react
npm ci
npm run dev
```

빌드 검증:

```bash
npm run build
npm run test:e2e:list
```

E2E 실행:

```bash
npm run test:e2e
```

## 6. 관리자 Frontend 실행

```bash
cd meeting/admin-react
npm ci
npm run dev
```

빌드 검증:

```bash
npm run build
npm run typecheck
npm run test:e2e:list
```

E2E 실행:

```bash
npm run test:e2e
```

## 7. 주요 서비스 포트

| 서비스 | 위치 | 기본 포트/경로 |
|---|---|---|
| NGINX | Docker Compose | `http://localhost:9000` |
| Spring API | container 내부 | `api:8080` |
| MySQL | container 내부 | `db:3306` |
| Redis | container 내부 | `redis:6379` |
| User SPA | NGINX static | `/` |
| Admin SPA | NGINX static | `/admin/` |
| API | NGINX reverse proxy | `/api/**` |
| WebSocket | NGINX reverse proxy | `/ws/**` |
| Media | NGINX static alias | `/media/**` |

## 8. 문제 발생 시 확인 순서

```bash
# compose 상태 확인
docker compose -f docker-compose.example.yml ps

# NGINX 로그
docker compose -f docker-compose.example.yml logs nginx

# API 로그
docker compose -f docker-compose.example.yml logs api

# Scheduler 로그
docker compose -f docker-compose.example.yml logs scheduler

# DB health 확인
docker compose -f docker-compose.example.yml logs db

# Redis health 확인
docker compose -f docker-compose.example.yml logs redis
```

## 9. 공개용 검증 체크리스트

```text
[ ] docker compose config가 통과한다.
[ ] docker compose up --build가 실행된다.
[ ] /health가 200을 반환한다.
[ ] /actuator/health가 응답한다.
[ ] /swagger-ui/index.html 접근이 가능하다.
[ ] react npm run build가 성공한다.
[ ] admin-react npm run build가 성공한다.
[ ] backend ./gradlew test가 성공한다.
[ ] .env 원본이 Git에 없다.
[ ] 실제 vendor secret, DB password, JWT secret이 없다.
[ ] backend/logs, backend/build, backend/bin, backend/.gradle이 Git에 없다.
```
