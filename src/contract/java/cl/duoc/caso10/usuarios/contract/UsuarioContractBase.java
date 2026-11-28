package cl.duoc.caso10.usuarios.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cl.duoc.caso10.usuarios.controller.UsuarioController;
import cl.duoc.caso10.usuarios.model.Usuario;
import cl.duoc.caso10.usuarios.service.UsuarioService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/**
 * Clase base de los tests de contrato generados por Spring Cloud Contract.
 *
 * <p>Usa standaloneSetup (sin contexto Spring ni base de datos): el servicio se simula y
 * cada contrato verifica la forma de la respuesta del controlador.
 */
public abstract class UsuarioContractBase {

    @Mock
    private UsuarioService service;

    @InjectMocks
    private UsuarioController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        Usuario ana = usuario(1L, "Ana", "admin", "ana@example.com");
        when(service.findAll()).thenReturn(List.of(ana));
        when(service.create(any(Usuario.class))).thenReturn(ana);

        RestAssuredMockMvc.standaloneSetup(controller);
    }

    private static Usuario usuario(Long id, String nombre, String rol, String email) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNombre(nombre);
        usuario.setRol(rol);
        usuario.setEmail(email);
        return usuario;
    }
}
