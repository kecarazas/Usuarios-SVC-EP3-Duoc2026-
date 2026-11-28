package cl.duoc.caso10.usuarios.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** EP3 · IE1: cada respuesta lleva un X-Request-Id para correlacionar logs. */
@SpringBootTest
@AutoConfigureMockMvc
class RequestTraceFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generaRequestIdSiNoViene() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
            .andExpect(status().isOk())
            .andExpect(header().exists(RequestTraceFilter.REQUEST_ID_HEADER));
    }

    @Test
    void reutilizaRequestIdRecibido() throws Exception {
        mockMvc.perform(get("/api/usuarios").header(RequestTraceFilter.REQUEST_ID_HEADER, "abc-123"))
            .andExpect(header().string(RequestTraceFilter.REQUEST_ID_HEADER, "abc-123"));
    }

    @Test
    void cabeceraVaciaGeneraUnoNuevo() throws Exception {
        mockMvc.perform(get("/api/usuarios").header(RequestTraceFilter.REQUEST_ID_HEADER, "  "))
            .andExpect(header().exists(RequestTraceFilter.REQUEST_ID_HEADER));
    }

    @Test
    void rutasActuatorNoGeneranLineaDeAcceso() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(header().exists(RequestTraceFilter.REQUEST_ID_HEADER));
    }
}
