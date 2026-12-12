package az.healthtrail.shared.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * The same OpenAPI setup for every service, picked up automatically by any service that has springdoc.
 * <ul>
 *   <li>Server "/": "Try it out" calls go to wherever Swagger UI was opened, which is the gateway,
 *       so requests take the same path as the frontend's.</li>
 *   <li>Bearer JWT scheme: paste an access token once with "Authorize" and it is sent with every call.</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
public class OpenApiAutoConfiguration {

    static final String BEARER = "bearer";

    @Bean
    @ConditionalOnMissingBean
    OpenAPI openApi(@Value("${spring.application.name}") String serviceName) {
        return new OpenAPI()
                .info(new Info().title("HealthTrail " + serviceName).version("demo"))
                .servers(List.of(new Server().url("/").description("Through the gateway")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Access token from /api/auth/login or /api/auth/demo-login")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
