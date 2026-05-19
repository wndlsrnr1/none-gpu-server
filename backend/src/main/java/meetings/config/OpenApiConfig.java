package meetings.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI (Swagger) 설정 클래스 / OpenAPI (Swagger) configuration class.
 * 
 * <p>
 * 맥락: Swagger UI를 통해 API 문서를 자동으로 생성하고 화면에 표시하기 위한 설정을 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>API 기본 정보(제목, 설명, 버전) 설정</li>
 *   <li>JWT Bearer 인증 스키마 설정</li>
 *   <li>서버 URL 및 보안 요구사항 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller Annotations -> OpenAPI -> Swagger UI
 *
 * <p>
 * 부작용: {@code /swagger-ui/index.html} 경로로 API 문서 페이지 제공
 * 
 * <p>
 * This class provides configuration for automatically generating and displaying
 * API documentation
 * through Swagger UI.
 * 
 * <p>
 * Main features:
 * <ul>
 * <li>API basic information settings (title, description, version)</li>
 * <li>JWT Bearer authentication schema settings</li>
 * <li>Server URL settings</li>
 * </ul>
 * 
 * <p>
 * Swagger UI access path: http://localhost:8080/swagger-ui/index.html
 * OpenAPI JSON document path: http://localhost:8080/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

        @Value("${app.backend.url:http://localhost:8080}")
        private String backendUrl;

        /**
         * Bean that creates OpenAPI configuration.
         * 
         * <p>
         * This method sets API document basic information, authentication schema, and
         * server information.
         * 
         * @return OpenAPI configuration object
         */
        @Bean
        public OpenAPI openAPI() {
                return new OpenAPI()
                                .info(createApiInfo())
                                .servers(createServers())
                                .components(createComponents())
                                .addSecurityItem(createSecurityRequirement());
        }

        /**
         * Creates API basic information.
         * 
         * @return API information object
         */
        private Info createApiInfo() {
                return new Info()
                                .title("Meetings Backend API")
                                .description("REST API documentation for the meeting management system.")
                                .version("1.0.0")
                                .contact(new Contact()
                                                .name("Meetings Team")
                                                .email("support@example.com"))
                                .license(new License()
                                                .name("Apache 2.0")
                                                .url("https://www.apache.org/licenses/LICENSE-2.0.html"));
        }

        /**
         * Creates server list.
         * 
         * <p>
         * Server URL is configured via {@code BACKEND_URL} environment variable.
         * Defaults to {@code http://localhost:8080} if not set.
         * 
         * @return Server list
         */
        private List<Server> createServers() {
                Server server = new Server()
                                .url(backendUrl)
                                .description("Backend API server");

                return List.of(server);
        }

        /**
         * Creates OpenAPI components.
         * 
         * <p>
         * Defines JWT Bearer authentication schema to allow authentication token input
         * in Swagger UI.
         * 
         * @return Components object
         */
        private Components createComponents() {
                SecurityScheme bearerAuth = new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter JWT token. Format: Bearer {token}");

                return new Components()
                                .addSecuritySchemes("bearerAuth", bearerAuth);
        }

        /**
         * Creates global security requirements.
         * 
         * <p>
         * Specifies that JWT authentication is required for all API endpoints.
         * Can be overridden at individual endpoints using @SecurityRequirement
         * annotation.
         * 
         * @return Security requirement object
         */
        private SecurityRequirement createSecurityRequirement() {
                return new SecurityRequirement()
                                .addList("bearerAuth");
        }
}
