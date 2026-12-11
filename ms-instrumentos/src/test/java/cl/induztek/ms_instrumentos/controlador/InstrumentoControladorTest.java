package cl.induztek.ms_instrumentos.controlador;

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

import cl.induztek.ms_instrumentos.modelo.EstadoCalibracion;
import cl.induztek.ms_instrumentos.modelo.Instrumento;
import cl.induztek.ms_instrumentos.repositorio.InstrumentoRepositorio;
import cl.induztek.ms_instrumentos.servicio.InstrumentoServicio;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class InstrumentoControladorTest {

    @Mock
    InstrumentoRepositorio repo;

    @Mock
    InstrumentoServicio servicio;

    MockMvc mvc;

    private static final String JSON =
            "{\"nombre\":\"Megger\",\"marcaModelo\":\"Fluke 1550C\",\"nroSerie\":\"A123\",\"vencimientoCalibracion\":\"2027-01-01\"}";

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new InstrumentoControlador(repo, servicio)).build();
    }

    private Instrumento instrumento() {
        Instrumento i = new Instrumento("Megger", "Fluke 1550C", "A123", LocalDate.of(2027, 1, 1));
        i.setId(1L);
        return i;
    }

    @Test
    void listar_devuelve_los_instrumentos() throws Exception {
        when(repo.findAll()).thenReturn(List.of(instrumento()));
        mvc.perform(get("/instrumentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Megger"))
                .andExpect(jsonPath("$[0].marcaModelo").value("Fluke 1550C"))
                .andExpect(jsonPath("$[0].nroSerie").value("A123"));
    }

    @Test
    void obtener_existente_devuelve_200() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(instrumento()));
        mvc.perform(get("/instrumentos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void obtener_inexistente_devuelve_404() throws Exception {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        mvc.perform(get("/instrumentos/9")).andExpect(status().isNotFound());
    }

    @Test
    void calibracion_devuelve_el_estado() throws Exception {
        when(servicio.calibracion(1L))
                .thenReturn(new EstadoCalibracion(1L, "Megger", LocalDate.of(2027, 1, 1), true, "Vigente"));
        mvc.perform(get("/instrumentos/1/calibracion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vigente").value(true))
                .andExpect(jsonPath("$.nombre").value("Megger"));
    }

    @Test
    void crear_devuelve_el_instrumento_creado() throws Exception {
        when(servicio.crear(any(Instrumento.class))).thenReturn(instrumento());
        mvc.perform(post("/instrumentos").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizar_devuelve_el_instrumento_actualizado() throws Exception {
        when(servicio.actualizar(eq(1L), any(Instrumento.class))).thenReturn(instrumento());
        mvc.perform(put("/instrumentos/1").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Megger"));
    }

    @Test
    void eliminar_existente_devuelve_204() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/instrumentos/1")).andExpect(status().isNoContent());
        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(delete("/instrumentos/9")).andExpect(status().isNotFound());
    }
}