package cl.duoc.caso10.usuarios.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * EP3 · IE1 — Trazabilidad de logs.
 *
 * <p>Asigna un identificador de correlación a cada petición (o reutiliza el que
 * venga en la cabecera {@code X-Request-Id}), lo deja en el MDC para que todas
 * las líneas de log de esa petición lo incluyan y lo devuelve en la respuesta.
 * Al terminar registra una línea de acceso con método, ruta, estado y duración.
 * Las rutas /actuator no se registran para no llenar los logs con los scrapes
 * de Prometheus y las probes de Kubernetes.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTraceFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    static final String MDC_REQUEST_ID = "requestId";
    private static final Logger LOG = LoggerFactory.getLogger(RequestTraceFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        long inicio = System.nanoTime();
        MDC.put(MDC_REQUEST_ID, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (!request.getRequestURI().startsWith("/actuator")) {
                long duracionMs = (System.nanoTime() - inicio) / 1_000_000;
                LOG.info("HTTP {} {} -> {} ({} ms)", request.getMethod(),
                        request.getRequestURI(), response.getStatus(), duracionMs);
            }
            MDC.remove(MDC_REQUEST_ID);
        }
    }
}
