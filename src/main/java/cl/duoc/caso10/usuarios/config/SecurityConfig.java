package cl.duoc.caso10.usuarios.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad HTTP del microservicio.
 *
 * <p>Este servicio corre detrás del cluster (ClusterIP) y la autenticación de usuarios
 * queda fuera del alcance de la evaluación, por eso se permite todo el tráfico. Lo que SÍ
 * aporta Spring Security es el conjunto de cabeceras de seguridad por defecto
 * (X-Content-Type-Options, X-Frame-Options, Cache-Control). CSRF se desactiva porque la
 * API es sin estado y no usa cookies de sesión.
 *
 * <p>{@code frameOptions.sameOrigin} mantiene operativa la consola H2 del perfil local.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
