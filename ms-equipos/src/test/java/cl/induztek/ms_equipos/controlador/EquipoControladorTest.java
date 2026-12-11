package cl.induztek.ms_equipos.controlador;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.induztek.ms_equipos.modelo.Equipo;
import cl.induztek.ms_equipos.repositorio.EquipoRepositorio;
import cl.induztek.ms_equipos.servicio.EquipoServicio;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class EquipoControladorTest {

    @Mock
    EquipoRepositorio repo;

    @Mock
    EquipoServicio servicio;

    @TempDir
    Path carpeta;

    MockMvc mvc;

    private static final String JSON =
            "{\"instalacionId\":1,\"tag\":\"TR-01\",\"tipo\":\"TRANSFORMADOR\",\"marca\":\"ABB\",\"nroSerie\":\"S1\",\"anio\":2020,\"datosPlaca\":\"placa\",\"maxContactos\":null}";

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new EquipoControlador(repo, servicio)).build();
    }

    private Equipo equipo() {
        Equipo e = new Equipo(1L, "TR-01", "TRANSFORMADOR", "ABB", "S1", 2020, "placa", null);
        e.setId(1L);
        return e;
    }

    @Test
    void listar_sin_filtro_devuelve_todos() throws Exception {
        when(repo.findAll()).thenReturn(List.of(equipo()));
        mvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tag").value("TR-01"))
                .andExpect(jsonPath("$[0].anio").value(2020));
    }

    @Test
    void listar_por_instalacion_usa_el_repositorio() throws Exception {
        when(repo.findByInstalacionId(1L)).thenReturn(List.of(equipo()));
        mvc.perform(get("/equipos").param("instalacionId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].instalacionId").value(1));
    }

    @Test
    void listar_por_cliente_usa_el_servicio() throws Exception {
        when(servicio.deCliente(1L)).thenReturn(List.of(equipo()));
        mvc.perform(get("/equipos").param("clienteId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].marca").value("ABB"));
    }

    @Test
    void obtener_existente_devuelve_200() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(equipo()));
        mvc.perform(get("/equipos/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void obtener_inexistente_devuelve_404() throws Exception {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        mvc.perform(get("/equipos/9")).andExpect(status().isNotFound());
    }

    @Test
    void crear_devuelve_el_equipo_creado() throws Exception {
        when(servicio.crear(any(Equipo.class))).thenReturn(equipo());
        mvc.perform(post("/equipos").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizar_devuelve_el_equipo_actualizado() throws Exception {
        when(servicio.actualizar(eq(1L), any(Equipo.class))).thenReturn(equipo());
        mvc.perform(put("/equipos/1").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tag").value("TR-01"));
    }

    @Test
    void eliminar_existente_devuelve_204() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/equipos/1")).andExpect(status().isNoContent());
        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(delete("/equipos/9")).andExpect(status().isNotFound());
    }

    @Test
    void subir_foto_devuelve_el_equipo_con_la_foto() throws Exception {
        Equipo e = equipo();
        e.setRutaFotoPlaca("equipo-1.png");
        when(servicio.guardarFoto(eq(1L), any(MultipartFile.class))).thenReturn(e);
        mvc.perform(multipart("/equipos/1/foto").file(new MockMultipartFile("foto", "placa.png", "image/png", new byte[] {1})))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rutaFotoPlaca").value("equipo-1.png"));
    }

    @Test
    void ver_foto_existente_devuelve_los_bytes() throws Exception {
        Path archivo = carpeta.resolve("f.png");
        Files.write(archivo, new byte[] {1, 2, 3});
        when(servicio.rutaFoto(1L)).thenReturn(archivo);
        mvc.perform(get("/equipos/1/foto"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    void ver_foto_que_no_existe_devuelve_404() throws Exception {
        when(servicio.rutaFoto(1L)).thenReturn(carpeta.resolve("no-existe.png"));
        mvc.perform(get("/equipos/1/foto")).andExpect(status().isNotFound());
    }
}