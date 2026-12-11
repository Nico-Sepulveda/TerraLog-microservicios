package cl.induztek.ms_usuarios.controlador;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.induztek.ms_usuarios.modelo.Usuario;
import cl.induztek.ms_usuarios.repositorio.UsuarioRepositorio;
import cl.induztek.ms_usuarios.servicio.UsuarioServicio;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UsuarioControladorTest {

    @Mock
    UsuarioRepositorio repo;

    @Mock
    UsuarioServicio servicio;

    MockMvc mvc;

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new UsuarioControlador(repo, servicio)).build();
    }

    private Usuario usuario() {
        Usuario u = new Usuario("Ana", "1-9", "a@x.cl", null, "TECNICO", null);
        u.setId(1L);
        return u;
    }

    @Test
    void listar_devuelve_los_usuarios() throws Exception {
        when(repo.findAll()).thenReturn(List.of(usuario()));
        mvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Ana"));
    }

    @Test
    void obtener_existente_devuelve_200() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario()));
        mvc.perform(get("/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("a@x.cl"));
    }

    @Test
    void obtener_inexistente_devuelve_404() throws Exception {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        mvc.perform(get("/usuarios/9")).andExpect(status().isNotFound());
    }

    @Test
    void crear_devuelve_el_usuario_creado() throws Exception {
        when(servicio.crear(any(Usuario.class))).thenReturn(usuario());
        mvc.perform(post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"a@x.cl\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizar_devuelve_el_usuario_actualizado() throws Exception {
        when(servicio.actualizar(eq(1L), any(Usuario.class))).thenReturn(usuario());
        mvc.perform(put("/usuarios/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"a@x.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"));
    }

    @Test
    void eliminar_existente_devuelve_204() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/usuarios/1")).andExpect(status().isNoContent());
        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(delete("/usuarios/9")).andExpect(status().isNotFound());
    }

    @Test
    void login_correcto_devuelve_el_usuario() throws Exception {
        when(servicio.login("a@x.cl", "secreta1")).thenReturn(Optional.of(usuario()));
        mvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"a@x.cl\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("a@x.cl"));
    }

    @Test
    void login_incorrecto_devuelve_401() throws Exception {
        when(servicio.login("a@x.cl", "mala")).thenReturn(Optional.empty());
        mvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"a@x.cl\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registro_devuelve_el_usuario_nuevo() throws Exception {
        when(servicio.registrar("Ana", "1-9", "a@x.cl", "secreta1")).thenReturn(usuario());
        mvc.perform(post("/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"rut\":\"1-9\",\"correo\":\"a@x.cl\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"));
    }

    @Test
    void registro_con_error_devuelve_el_codigo_y_el_mensaje() throws Exception {
        when(servicio.registrar(any(), any(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatusCode.valueOf(409), "Correo repetido"));
        mvc.perform(post("/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"rut\":\"1-9\",\"correo\":\"a@x.cl\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo repetido"));
    }

    @Test
    void solicitar_codigo_llama_al_servicio() throws Exception {
        mvc.perform(post("/usuarios/recuperar/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"a@x.cl\"}"))
                .andExpect(status().isOk());
        verify(servicio).solicitarCodigo("a@x.cl");
    }

    @Test
    void confirmar_codigo_llama_al_servicio() throws Exception {
        mvc.perform(post("/usuarios/recuperar/confirmar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"a@x.cl\",\"codigo\":\"123456\",\"nuevaClave\":\"nueva123\"}"))
                .andExpect(status().isOk());
        verify(servicio).restablecer("a@x.cl", "123456", "nueva123");
    }

    @Test
    void perfil_devuelve_el_usuario_actualizado() throws Exception {
        when(servicio.actualizarPerfil(1L, "Ana", "a@x.cl")).thenReturn(usuario());
        mvc.perform(put("/usuarios/1/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"a@x.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void cambiar_clave_llama_al_servicio() throws Exception {
        mvc.perform(put("/usuarios/1/clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actual\":\"secreta1\",\"nueva\":\"nueva123\"}"))
                .andExpect(status().isOk());
        verify(servicio).cambiarClave(1L, "secreta1", "nueva123");
    }
}