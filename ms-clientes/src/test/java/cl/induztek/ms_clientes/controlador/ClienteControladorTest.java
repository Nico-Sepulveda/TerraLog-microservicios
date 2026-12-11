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

import cl.induztek.ms_clientes.modelo.Cliente;
import cl.induztek.ms_clientes.repositorio.ClienteRepositorio;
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
class ClienteControladorTest {

    @Mock
    ClienteRepositorio repo;

    MockMvc mvc;

    private static final String JSON = "{\"id\":50,\"razonSocial\":\"Envases Pacifico\",\"rut\":\"76.123.456-7\"}";

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new ClienteControlador(repo)).build();
    }

    private Cliente cliente() {
        Cliente c = new Cliente("Envases Pacifico", "76.123.456-7");
        c.setId(1L);
        return c;
    }

    @Test
    void listar_devuelve_los_clientes() throws Exception {
        when(repo.findAll()).thenReturn(List.of(cliente()));
        mvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].razonSocial").value("Envases Pacifico"))
                .andExpect(jsonPath("$[0].rut").value("76.123.456-7"));
    }

    @Test
    void obtener_existente_devuelve_200() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(cliente()));
        mvc.perform(get("/clientes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void obtener_inexistente_devuelve_404() throws Exception {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        mvc.perform(get("/clientes/9")).andExpect(status().isNotFound());
    }

    @Test
    void crear_ignora_el_id_que_viene_en_el_cuerpo() throws Exception {
        when(repo.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.razonSocial").value("Envases Pacifico"));
    }

    @Test
    void actualizar_existente_usa_el_id_de_la_ruta() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        when(repo.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(put("/clientes/1").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(put("/clientes/9").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminar_existente_devuelve_204() throws Exception {
        when(repo.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/clientes/1")).andExpect(status().isNoContent());
        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_404() throws Exception {
        when(repo.existsById(9L)).thenReturn(false);
        mvc.perform(delete("/clientes/9")).andExpect(status().isNotFound());
    }
}