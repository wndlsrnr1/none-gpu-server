# 1단계: 프로덕션 번들을 생성하는 빌드 스테이지
FROM node:20-alpine AS builder

WORKDIR /app

ARG VITE_PUBLIC_BASE_URL=https://example.com
ARG VITE_PUBLIC_WS_BASE_URL=wss://example.com
ENV VITE_PUBLIC_BASE_URL=$VITE_PUBLIC_BASE_URL
ENV VITE_PUBLIC_WS_BASE_URL=$VITE_PUBLIC_WS_BASE_URL

# 의존성 설치를 위한 package.json 복사
COPY package*.json ./

# 의존성 설치 (CI 환경과 동일하게)
RUN npm ci

# 소스 코드 복사
COPY . .

# 빌드 실행 (dist 폴더 생성)
RUN npm run build

# 2단계: dist 결과물을 볼륨에 싱크하는 러너 스테이지
FROM alpine:3.20

WORKDIR /app

# 빌드 결과물을 임시 경로로 복사
COPY --from=builder /app/dist /opt/dist

# 볼륨 마운트 포인트 지정
VOLUME ["/app/dist"]

# 컨테이너 시작 시 실행될 명령어
# 1. /app/dist 디렉토리 확보
# 2. 기존 파일 정리 (선택적)
# 3. 새로운 빌드 결과물 복사
# 4. 컨테이너가 즉시 종료되지 않도록 대기
CMD ["sh", "-c", "mkdir -p /app/dist; rm -rf /app/dist/* /app/dist/.[!.]* /app/dist/..?* 2>/dev/null || true; cp -a /opt/dist/. /app/dist/; exec tail -f /dev/null"]
