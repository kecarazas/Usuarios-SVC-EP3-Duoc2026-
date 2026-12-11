package cl.duoc.caso10.usuarios.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS: solo los orígenes configurados en {@code cors.allowed-origins} (lista separada
 * por comas) pueden llamar a la API desde un navegador. Por defecto, el frontend local.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] origenesPermitidos;

    public WebConfig(@Value("${cors.allowed-origins:http://localhost:3000}") String... origenesPermitidos) {
        this.origenesPermitidos = origenesPermitidos.clone();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins(origenesPermitidos)
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(false);
    }
}
