package cl.duoc.caso10.usuarios.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** CORS: el origen configurado puede llamar a la API; cualquier otro es rechazado. */
@SpringBootTest
@AutoConfigureMockMvc
class WebConfigTest {

    private static final String ORIGEN_PERMITIDO = "http://localhost:3000";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void preflightDesdeOrigenPermitidoEsAceptado() throws Exception {
        mockMvc.perform(options("/api/usuarios")
                .header("Origin", ORIGEN_PERMITIDO)
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", ORIGEN_PERMITIDO));
    }

    @Test
    void preflightDesdeOtroOrigenEsRechazado() throws Exception {
        mockMvc.perform(options("/api/usuarios")
                .header("Origin", "http://sitio-malicioso.example")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
    }
}
