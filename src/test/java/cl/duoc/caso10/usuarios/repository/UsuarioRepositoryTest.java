package cl.duoc.caso10.usuarios.repository;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.caso10.usuarios.model.Usuario;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Persistencia real contra H2 en memoria (sin mocks). */
@DataJpaTest
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository repository;

    @Test
    void guardaYRecuperaUnUsuario() {
        Usuario guardado = repository.save(usuario("Ana", "admin", "ana@example.com"));

        Optional<Usuario> recuperado = repository.findById(guardado.getId());

        assertThat(guardado.getId()).isNotNull();
        assertThat(recuperado).isPresent();
        assertThat(recuperado.get().getNombre()).isEqualTo("Ana");
        assertThat(recuperado.get().getEmail()).isEqualTo("ana@example.com");
    }

    @Test
    void eliminaUnUsuario() {
        Usuario guardado = repository.save(usuario("Luis", "operador", "luis@example.com"));

        repository.deleteById(guardado.getId());

        assertThat(repository.findById(guardado.getId())).isEmpty();
    }

    private static Usuario usuario(String nombre, String rol, String email) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setRol(rol);
        usuario.setEmail(email);
        return usuario;
    }
}
