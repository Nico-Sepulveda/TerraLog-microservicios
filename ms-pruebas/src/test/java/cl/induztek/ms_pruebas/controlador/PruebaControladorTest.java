package cl.induztek.ms_pruebas.controlador;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.induztek.ms_pruebas.modelo.Medicion;
import cl.induztek.ms_pruebas.modelo.Prueba;
import cl.induztek.ms_pruebas.modelo.PruebaDetalle;
import cl.induztek.ms_pruebas.modelo.SolicitudPrueba;
import cl.induztek.ms_pruebas.servicio.PruebaServicio;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PruebaControladorTest {

    @Mock
    PruebaServicio servicio;

    MockMvc mvc;

    @BeforeEach
    void iniciar() {
        mvc = MockMvcBuilders.standaloneSetup(new PruebaControlador(servicio)).build();
    }

    private Prueba prueba() {
        Prueba p = new Prueba(1L, "TTR", 1L, true, null, "APROBADO", "ok");
        p.setId(10L);
        return p;
    }

    private PruebaDetalle detalle() {
        Medicion m = new Medicion(10L, "relacionMedida", "Relación medida", 100.4, "", false);
        return new PruebaDetalle(prueba(), List.of(m));
    }

    @Test
    void listar_por_protocolo_devuelve_las_pruebas() throws Exception {
        when(servicio.listar(1L)).thenReturn(List.of(prueba()));
        mvc.perform(get("/pruebas").param("protocoloId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipoPrueba").value("TTR"))
                .andExpect(jsonPath("$[0].realizada").value(true))
                .andExpect(jsonPath("$[0].resultado").value("APROBADO"));
    }

    @Test
    void cantidad_realizadas_devuelve_un_numero() throws Exception {
        when(servicio.cantidadRealizadas(1L)).thenReturn(2L);
        mvc.perform(get("/pruebas/cantidad-realizadas").param("protocoloId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));
    }

    @Test
    void detalle_devuelve_la_prueba_y_sus_mediciones() throws Exception {
        when(servicio.detalle(10L)).thenReturn(detalle());
        mvc.perform(get("/pruebas/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prueba.id").value(10))
                .andExpect(jsonPath("$.mediciones[0].clave").value("relacionMedida"))
                .andExpect(jsonPath("$.mediciones[0].valor").value(100.4))
                .andExpect(jsonPath("$.mediciones[0].calculado").value(false));
    }

    @Test
    void detalle_inexistente_devuelve_404() throws Exception {
        when(servicio.detalle(9L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Prueba no encontrada"));
        mvc.perform(get("/pruebas/9")).andExpect(status().isNotFound());
    }

    @Test
    void registrar_devuelve_el_detalle() throws Exception {
        when(servicio.registrar(any(SolicitudPrueba.class))).thenReturn(detalle());
        mvc.perform(post("/pruebas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"protocoloId\":1,\"tipoPrueba\":\"TTR\",\"instrumentoId\":1,\"realizada\":true,\"motivoNoRealizada\":null,\"comentario\":null,\"maxContactos\":null,\"valores\":{\"relacionTeorica\":100.0,\"relacionMedida\":100.4,\"posicion\":1.0}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prueba.tipoPrueba").value("TTR"));
    }

    @Test
    void actualizar_comentario_devuelve_la_prueba() throws Exception {
        when(servicio.actualizarComentario(10L, "nuevo")).thenReturn(prueba());
        mvc.perform(patch("/pruebas/10/comentario").contentType(MediaType.APPLICATION_JSON).content("{\"comentario\":\"nuevo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void eliminar_devuelve_204() throws Exception {
        mvc.perform(delete("/pruebas/10")).andExpect(status().isNoContent());
        verify(servicio).eliminar(10L);
    }
}