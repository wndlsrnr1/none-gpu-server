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

실행 후 정상적으로 구동되었는지 확인합니다.

```bash
# NGINX health 상태 확인
curl http://localhost:9000/health

# NGINX를 통과하는 Spring actuator health 상태 확인
curl http://localhost:9000/actuator/health

# Swagger UI 접속
open http://localhost:9000/swagger-ui/index.html

# 사용자 웹 애플리케이션 접속
open http://localhost:9000

# 관리자 웹 애플리케이션 접속
open http://localhost:9000/admin/
```

## 3. 환경 변수 준비

공개 저장소에는 실제 서비스의 보안 키(secret)를 포함하지 않습니다. 제공된 예제 파일을 복사한 뒤 로컬 환경에 맞춰 값을 채워 사용합니다.

```bash
cd meeting
cp .env.example .env
cp backend/.env.example backend/.env
```

입력 시 주의해야 할 환경 변수 항목들입니다.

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

실제 배포 환경에서는 `change-me`와 같은 기본값이나 빈 secret, 실제 vendor endpoint, 운영 DB 계정 정보가 Git에 노출되지 않도록 절대적으로 유의해야 합니다.

## 4. 백엔드 단독 실행

```bash
cd meeting/backend

# 테스트 실행
./gradlew clean test

# API 모드로 실행
APP_MODE=api ./gradlew bootRun

# Scheduler 모드로 실행
APP_MODE=scheduler ./gradlew bootRun

# Worker 모드로 실행
APP_MODE=worker ./gradlew bootRun
```

API 모드 실행 시 정상 구동을 확인하는 기본 명령은 다음과 같습니다.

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

E2E 테스트 실행:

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

E2E 테스트 실행:

```bash
npm run test:e2e
```

## 7. 주요 서비스 포트 안내

| 서비스 | 위치 | 기본 포트/경로 |
|---|---|---|
| NGINX | Docker Compose 컨테이너 | `http://localhost:9000` |
| Spring API | 컨테이너 내부 네트워크 | `api:8080` |
| MySQL | 컨테이너 내부 네트워크 | `db:3306` |
| Redis | 컨테이너 내부 네트워크 | `redis:6379` |
| User SPA | NGINX static 리소스 서빙 | `/` |
| Admin SPA | NGINX static 리소스 서빙 | `/admin/` |
| API | NGINX reverse proxy 라우팅 | `/api/**` |
| WebSocket | NGINX reverse proxy 라우팅 | `/ws/**` |
| Media | NGINX static alias 디렉토리 | `/media/**` |

## 8. 문제 발생 시 확인 순서

```bash
# 전체 compose 컨테이너 구동 상태 확인
docker compose -f docker-compose.example.yml ps

# NGINX 접근 및 에러 로그 확인
docker compose -f docker-compose.example.yml logs nginx

# API 노드 로그 확인
docker compose -f docker-compose.example.yml logs api

# Scheduler 노드 로그 확인
docker compose -f docker-compose.example.yml logs scheduler

# DB 컨테이너 health 상태 및 로그 확인
docker compose -f docker-compose.example.yml logs db

# Redis 컨테이너 health 상태 및 로그 확인
docker compose -f docker-compose.example.yml logs redis
```

## 9. 공개용 검증 체크리스트

```text
[ ] docker compose config 명령이 성공적으로 통과한다.
[ ] docker compose up --build 명령이 오류 없이 실행된다.
[ ] /health 엔드포인트가 HTTP 200 상태 코드를 반환한다.
[ ] /actuator/health 엔드포인트가 정상적으로 응답한다.
[ ] /swagger-ui/index.html 페이지에 정상적으로 접근할 수 있다.
[ ] react 디렉토리에서 npm run build가 성공한다.
[ ] admin-react 디렉토리에서 npm run build가 성공한다.
[ ] backend 디렉토리에서 ./gradlew test가 모두 성공한다.
[ ] 실제 값들이 채워진 .env 원본 파일이 Git 저장소에 포함되어 있지 않다.
[ ] 실제 vendor secret, DB password, JWT secret 등의 민감 정보가 소스 코드에 남아 있지 않다.
[ ] backend/logs, backend/build, backend/bin, backend/.gradle 등의 빌드 및 실행 산출물이 Git 저장소에 포함되어 있지 않다.
```
