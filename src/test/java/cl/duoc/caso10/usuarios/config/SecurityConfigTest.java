package cl.duoc.caso10.usuarios.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** La API sigue abierta (sin login ni CSRF) pero responde con las cabeceras de seguridad. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiAccesibleSinCredencialesNiTokenCsrf() throws Exception {
        mockMvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Sec\",\"rol\":\"test\",\"email\":\"sec@example.com\"}"))
            .andExpect(status().isCreated());
        mockMvc.perform(get("/api/usuarios")).andExpect(status().isOk());
    }

    @Test
    void respondeConCabecerasDeSeguridad() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));
    }
}
