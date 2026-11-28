package cl.duoc.caso10.usuarios;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.caso10.usuarios.controller.FallasController;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** EP3: el endpoint de fallas solo responde 500 cuando está habilitado. */
class FallasControllerTest {

    @Test
    void deshabilitadoResponde404() {
        var respuesta = new FallasController(false).provocarError();
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void habilitadoResponde500() {
        var respuesta = new FallasController(true).provocarError();
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(respuesta.getBody()).containsEntry("error", "falla inyectada");
    }
}
