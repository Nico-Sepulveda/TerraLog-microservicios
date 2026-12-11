package cl.induztek.ms_usuarios.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.induztek.ms_usuarios.modelo.Usuario;
import cl.induztek.ms_usuarios.repositorio.UsuarioRepositorio;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UsuarioServicioTest {

    @Mock
    UsuarioRepositorio repo;

    PasswordEncoder codificador = new BCryptPasswordEncoder();
    UsuarioServicio servicio;

    @BeforeEach
    void iniciar() {
        servicio = new UsuarioServicio(repo, codificador);
    }

    private Usuario usuario(Long id, String correo, String clavePlana) {
        Usuario u = new Usuario("Ana", "1-9", correo, codificador.encode(clavePlana), "TECNICO", null);
        u.setId(id);
        return u;
    }

    private int estado(Executable accion) {
        return assertThrows(ResponseStatusException.class, accion).getStatusCode().value();
    }

    @Test
    void login_correcto() {
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        assertTrue(servicio.login("a@x.cl", "secreta1").isPresent());
    }

    @Test
    void login_con_clave_incorrecta_no_entra() {
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        assertTrue(servicio.login("a@x.cl", "otra").isEmpty());
    }

    @Test
    void login_de_usuario_inactivo_no_entra() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        u.setActivo(false);
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(u));
        assertTrue(servicio.login("a@x.cl", "secreta1").isEmpty());
    }

    @Test
    void login_con_datos_nulos_no_entra() {
        assertTrue(servicio.login(null, "x").isEmpty());
        assertTrue(servicio.login("a@x.cl", null).isEmpty());
    }

    @Test
    void crear_guarda_la_clave_encriptada_y_borra_el_id() {
        Usuario nuevo = new Usuario("Ana", "1-9", "a@x.cl", "secreta1", "TECNICO", null);
        nuevo.setId(99L);
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario r = servicio.crear(nuevo);
        assertNull(r.getId());
        assertNotEquals("secreta1", r.getClave());
        assertTrue(codificador.matches("secreta1", r.getClave()));
    }

    @Test
    void crear_sin_clave_da_error_400() {
        Usuario nuevo = new Usuario("Ana", "1-9", "a@x.cl", " ", "TECNICO", null);
        assertEquals(400, estado(() -> servicio.crear(nuevo)));
    }

    @Test
    void actualizar_sin_clave_conserva_la_anterior_y_el_codigo() {
        Usuario actual = usuario(1L, "a@x.cl", "secreta1");
        actual.setCodigoRecuperacion("cod");
        when(repo.findById(1L)).thenReturn(Optional.of(actual));
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario datos = new Usuario("Beto", "2-7", "b@x.cl", "", "TECNICO", null);
        Usuario r = servicio.actualizar(1L, datos);
        assertEquals(actual.getClave(), r.getClave());
        assertEquals(1L, r.getId());
        assertEquals("cod", r.getCodigoRecuperacion());
    }

    @Test
    void actualizar_con_clave_nueva_la_encripta() {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario datos = new Usuario("Beto", "2-7", "b@x.cl", "nueva123", "TECNICO", null);
        Usuario r = servicio.actualizar(1L, datos);
        assertTrue(codificador.matches("nueva123", r.getClave()));
    }

    @Test
    void actualizar_usuario_inexistente_da_error_404() {
        when(repo.findById(5L)).thenReturn(Optional.empty());
        assertEquals(404, estado(() -> servicio.actualizar(5L, new Usuario())));
    }

    @Test
    void registrar_crea_un_tecnico_con_clave_encriptada() {
        when(repo.findByCorreo("n@x.cl")).thenReturn(Optional.empty());
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario r = servicio.registrar(" Ana ", "1-9", " n@x.cl ", "secreta1");
        assertEquals("Ana", r.getNombre());
        assertEquals("TECNICO", r.getRol());
        assertTrue(codificador.matches("secreta1", r.getClave()));
    }

    @Test
    void registrar_con_datos_incompletos_o_clave_corta_da_error_400() {
        assertEquals(400, estado(() -> servicio.registrar("", "1-9", "a@x.cl", "secreta1")));
        assertEquals(400, estado(() -> servicio.registrar("Ana", "1-9", "", "secreta1")));
        assertEquals(400, estado(() -> servicio.registrar("Ana", "1-9", "a@x.cl", "123")));
    }

    @Test
    void registrar_con_correo_repetido_da_error_409() {
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        assertEquals(409, estado(() -> servicio.registrar("Ana", "1-9", "a@x.cl", "secreta1")));
    }

    @Test
    void solicitar_codigo_guarda_un_codigo_encriptado_con_vencimiento() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(u));
        servicio.solicitarCodigo("a@x.cl");
        assertNotNull(u.getCodigoRecuperacion());
        assertTrue(u.getCodigoExpira() > System.currentTimeMillis());
        verify(repo).save(u);
    }

    @Test
    void solicitar_codigo_con_correo_vacio_o_inexistente_no_guarda_nada() {
        when(repo.findByCorreo("x@x.cl")).thenReturn(Optional.empty());
        servicio.solicitarCodigo("");
        servicio.solicitarCodigo(null);
        servicio.solicitarCodigo("x@x.cl");
        verify(repo, never()).save(any(Usuario.class));
    }

    @Test
    void restablecer_con_codigo_correcto_cambia_la_clave_y_borra_el_codigo() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        u.setCodigoRecuperacion(codificador.encode("123456"));
        u.setCodigoExpira(System.currentTimeMillis() + 60_000);
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(u));
        servicio.restablecer("a@x.cl", " 123456 ", "nueva123");
        assertTrue(codificador.matches("nueva123", u.getClave()));
        assertNull(u.getCodigoRecuperacion());
        assertNull(u.getCodigoExpira());
        verify(repo).save(u);
    }

    @Test
    void restablecer_con_codigo_incorrecto_da_error_400() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        u.setCodigoRecuperacion(codificador.encode("123456"));
        u.setCodigoExpira(System.currentTimeMillis() + 60_000);
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(u));
        assertEquals(400, estado(() -> servicio.restablecer("a@x.cl", "999999", "nueva123")));
    }

    @Test
    void restablecer_con_codigo_vencido_da_error_400() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        u.setCodigoRecuperacion(codificador.encode("123456"));
        u.setCodigoExpira(System.currentTimeMillis() - 1000);
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.of(u));
        assertEquals(400, estado(() -> servicio.restablecer("a@x.cl", "123456", "nueva123")));
    }

    @Test
    void restablecer_con_correo_inexistente_o_clave_corta_da_error_400() {
        when(repo.findByCorreo("zz@x.cl")).thenReturn(Optional.empty());
        assertEquals(400, estado(() -> servicio.restablecer("zz@x.cl", "123456", "nueva123")));
        assertEquals(400, estado(() -> servicio.restablecer("a@x.cl", "123456", "123")));
    }

    @Test
    void actualizar_perfil_cambia_nombre_y_correo() {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        when(repo.findByCorreo("nuevo@x.cl")).thenReturn(Optional.empty());
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario r = servicio.actualizarPerfil(1L, " Nuevo ", "nuevo@x.cl");
        assertEquals("Nuevo", r.getNombre());
        assertEquals("nuevo@x.cl", r.getCorreo());
    }

    @Test
    void actualizar_perfil_con_correo_de_otro_usuario_da_error_409() {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        when(repo.findByCorreo("o@x.cl")).thenReturn(Optional.of(usuario(2L, "o@x.cl", "secreta1")));
        assertEquals(409, estado(() -> servicio.actualizarPerfil(1L, "Ana", "o@x.cl")));
    }

    @Test
    void actualizar_perfil_incompleto_da_error_400() {
        assertEquals(400, estado(() -> servicio.actualizarPerfil(1L, "", "a@x.cl")));
        assertEquals(400, estado(() -> servicio.actualizarPerfil(1L, "Ana", " ")));
    }

    @Test
    void cambiar_clave_con_la_actual_correcta() {
        Usuario u = usuario(1L, "a@x.cl", "secreta1");
        when(repo.findById(1L)).thenReturn(Optional.of(u));
        servicio.cambiarClave(1L, "secreta1", "nueva123");
        assertTrue(codificador.matches("nueva123", u.getClave()));
        verify(repo).save(u);
    }

    @Test
    void cambiar_clave_con_la_actual_incorrecta_da_error_401() {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@x.cl", "secreta1")));
        assertEquals(401, estado(() -> servicio.cambiarClave(1L, "mala", "nueva123")));
        assertEquals(401, estado(() -> servicio.cambiarClave(1L, "", "nueva123")));
    }

    @Test
    void cambiar_clave_con_nueva_corta_da_error_400() {
        assertEquals(400, estado(() -> servicio.cambiarClave(1L, "secreta1", "123")));
    }
}