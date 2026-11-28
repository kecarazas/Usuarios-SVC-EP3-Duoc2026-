package cl.duoc.caso10.usuarios.controller;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * EP3 · IE1/IE4 — Inyección controlada de fallas.
 *
 * <p>Permite provocar respuestas 5xx a propósito para comprobar que el panel de
 * errores y la alerta de Prometheus reaccionan. Está APAGADO por defecto
 * (responde 404); se enciende con la variable de entorno APP_FALLAS_ENABLED=true.
 */
@RestController
@RequestMapping("/api/diagnostico")
public class FallasController {

    private static final Logger LOG = LoggerFactory.getLogger(FallasController.class);

    private final boolean habilitado;

    public FallasController(@Value("${app.fallas.enabled:false}") boolean habilitado) {
        this.habilitado = habilitado;
    }

    @GetMapping("/error")
    public ResponseEntity<Map<String, String>> provocarError() {
        if (!habilitado) {
            return ResponseEntity.notFound().build();
        }
        LOG.error("Falla inyectada a propósito para validar el panel y la alerta de 5xx");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "falla inyectada"));
    }
}
