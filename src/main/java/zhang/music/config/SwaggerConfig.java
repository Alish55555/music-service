package zhang.music.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Swagger/OpenAPI 配置类
 * 配置用户端和管理端接口文档分组
 */
@Configuration
public class SwaggerConfig {

    /**
     * 默认的 OpenAPI 配置
     */
    @Bean
    @Primary
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("音乐系统 - API 文档")
                        .description("包含用户端和管理端所有接口")
                        .version("v1.0")
                        .contact(new Contact()
                                .name("Developer")
                                .email("dev@example.com")));
    }

    /**
     * 用户端接口分组配置
     * 只包含 /user/** 路径的接口
     */
    @Bean
    public GroupedOpenApi userApi() {
        return GroupedOpenApi.builder()
                .group("01-用户端接口")
                .pathsToMatch("/user/**")
                .build();
    }

    /**
     * 管理端接口分组配置
     * 只包含 /admin/** 路径的接口
     */
    @Bean
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("02-管理端接口")
                .pathsToMatch("/admin/**")
                .build();
    }
}
