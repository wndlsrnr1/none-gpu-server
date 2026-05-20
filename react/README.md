# Meeting Flow Frontend

React와 Vite를 기반으로 구축된 일반 사용자용 프론트엔드 애플리케이션입니다. 사용자가 회의 세션을 생성하고, 실시간으로 녹음을 진행하며, 원하는 회의록 템플릿을 선택하고, 최종 생성된 회의록을 편집 및 문서 파일로 다운로드하는 일련의 핵심 워크플로우를 모두 담당합니다.

## 환경 변수

애플리케이션 구동 시 백엔드 및 실시간 통신 서버와 연결하기 위해 아래와 같은 환경 변수 설정이 필요합니다.

```bash
VITE_PUBLIC_BASE_URL=https://example.com
VITE_PUBLIC_WS_BASE_URL=wss://example.com
```

## 개발

로컬 환경에서 개발 서버를 구동하기 위한 명령어입니다.

```bash
npm ci
npm run dev
```

## 빌드

프로덕션 환경 배포를 위한 정적 파일 빌드 명령어입니다.

```bash
npm run build
```
