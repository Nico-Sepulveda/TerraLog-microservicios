package cl.induztek.ms_clientes.controlador;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.induztek.ms_clientes.modelo.Instalacion;
import cl.induztek.ms_clientes.repositorio.InstalacionRepositorio;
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
class InstalacionControladorTest {

    @Mock
    InstalacionRepositorio repo;

    MockMvc mvc;

    private static final String JSON =
            "{\"id\":50,\"clienteId\":1,\"nombre\":\"Planta Norte\",\"comuna\":\"Maipu\",\"observacionesAcceso\":\"Porteria 2\"}";

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new InstalacionControlador(repo)).build();
    }

    private Instalacion instalacion() {
        Instalacion i = new Instalacion(1L, "Planta Norte", "Maipu", "Porteria 2");
        i.setId(1L);
        return i;
    }

    @Test
    void listar_sin_filtro_devuelve_todas() throws Exception {
        when(repo.findAll()).thenReturn(List.of(instalacion()));
        mvc.perform(get("/instalaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Planta Norte"))
                .andExpect(jsonPath("$[0].comuna").value("Maipu"))
                .andExpect(jsonPath("$[0].observacionesAcceso").value("Porteria 2"));
    }

    @Test
    void listar_con_clienteId_filtra_por_cliente() throws Exception {
        when(repo.findByClienteId(1L)).thenReturn(List.of(instalacion()));
        mvc.perform(get("/instalaciones").param("clienteId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clienteId").value(1));
    }

    @Test
    void obtener_existente_devuelve_200() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(instalacion()));
        mvc.perform(get("/instalaciones/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void obtener_inexistente_devuelve_404() throws Exception {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        mvc.perform(get("/instalaciones/9")).andExpect(status().isNotFound());
    }

    @Test
    void crear_ignora_el_id_que_viene_en_el_cuerpo() throws Exception {
        when(repo.save(any(Instalacion.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/instalaciones").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.nombre").value("Planta Norte"));
    }

    @Test
    void actualizar_existente_usa_el_id_de_la_ruta() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        when(repo.save(any(Instalacion.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(put("/instalaciones/1").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(put("/instalaciones/9").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminar_existente_devuelve_204() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/instalaciones/1")).andExpect(status().isNoContent());
        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(delete("/instalaciones/9")).andExpect(status().isNotFound());
    }
}