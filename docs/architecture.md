# Architecture

## 개요

Meeting Flow는 사용자 프론트엔드, 관리자 프론트엔드, Spring Boot 백엔드, MySQL, Redis, Nginx로 구성된 회의록 자동화 시스템입니다. 백엔드는 하나의 코드베이스를 `APP_MODE`로 나누어 API 요청 처리, 비동기 작업 처리, 주기 작업을 분리합니다.

## 서비스 경계

- `react/`: 사용자용 SPA입니다. 회의 생성, 녹음, 템플릿 선택, 회의록 편집, 문서 다운로드 흐름을 담당합니다.
- `admin-react/`: 관리자용 SPA입니다. 사용자, 주문, 크레딧, 문의, 운영 지표를 확인합니다.
- `backend/`: Spring Boot REST API입니다. 인증, 회사/사용자 범위 검증, 회의 세션, STT, 회의록, 결제/크레딧, 관리자 API를 담당합니다.
- `nginx/`: Docker 내부 reverse proxy입니다. 정적 파일, API, WebSocket, media 파일 경로를 단일 HTTP 진입점으로 묶습니다.

## 백엔드 실행 모드

- `api`: HTTP API와 WebSocket 요청을 처리합니다.
- `worker`: STT/AI 회의록 생성처럼 오래 걸리는 비동기 작업을 처리합니다.
- `scheduler`: 만료, 정리, 주기성 업무를 처리합니다.
- `migrate`: 데이터베이스 마이그레이션 실행 후 종료되는 일회성 모드입니다.

## 데이터 흐름

1. 사용자가 회의 세션을 만들고 녹음 또는 파일을 업로드합니다.
2. API 서버가 사용자와 회사 범위를 검증한 뒤 작업을 저장합니다.
3. worker가 STT 결과를 가져오고 AI 회의록 생성을 진행합니다.
4. 결과는 MySQL에 저장되고 진행 상태는 Redis/DB 기반으로 조회됩니다.
5. 사용자는 프론트엔드에서 회의록을 편집하고 PDF/DOCX로 내려받습니다.

## 설계 포인트

- API, worker, scheduler를 분리해 긴 작업이 HTTP 요청 처리량에 영향을 덜 주도록 구성했습니다.
- Docker Nginx가 `/api`, `/ws`, `/media`, 정적 SPA를 한 곳에서 라우팅합니다.
- Host Nginx는 TLS와 외부 STT 서비스 프록시를 담당하고, Docker Nginx는 애플리케이션 내부 진입점 역할을 합니다.
- 실제 비밀값은 `.env`로만 주입하며 공개 저장소에는 예제 파일만 둡니다.
