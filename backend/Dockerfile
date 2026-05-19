# 빌드 스테이지
FROM gradle:8.5-jdk17 AS build

WORKDIR /app

# Gradle 의존성 캐시를 위한 설정 파일 복사
COPY build.gradle settings.gradle ./
COPY gradle ./gradle

# 의존성 다운로드 (캐시 최적화)
RUN gradle dependencies --no-daemon || true

# 소스 코드 복사
COPY src ./src

# JAR 파일 빌드
RUN gradle clean bootJar --no-daemon -x test

# 런타임 스테이지
FROM eclipse-temurin:17-jre-jammy

# ffmpeg 설치 (오디오 파일 duration 추출용)
RUN apt-get update && \
    apt-get install -y --no-install-recommends ffmpeg wget && \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app



# 비root 사용자 생성
RUN groupadd -r spring && \
    useradd -r -u 1000 -g spring -s /bin/false spring

# 저장소/비공개 로그 디렉토리 준비
RUN mkdir -p /app/volumes /app/logs && \
    chown spring:spring /app/volumes /app/logs

# 빌드 스테이지에서 JAR 파일 복사
COPY --from=build /app/build/libs/meetings-0.0.1-SNAPSHOT.jar app.jar

# 소유권 변경
RUN chown spring:spring app.jar



# 비root 사용자로 전환
USER spring:spring



# 포트 노출
EXPOSE 8080

# 헬스체크
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# 애플리케이션 실행
ENTRYPOINT ["java", "-jar", "app.jar"]
