package cl.induztek.ms_instrumentos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cl.induztek.ms_instrumentos.modelo.EstadoCalibracion;
import cl.induztek.ms_instrumentos.modelo.Instrumento;
import cl.induztek.ms_instrumentos.repositorio.InstrumentoRepositorio;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class InstrumentoServicioTest {

    @Mock
    InstrumentoRepositorio repo;

    InstrumentoServicio servicio;

    @BeforeEach
    void iniciar() {
        servicio = new InstrumentoServicio(repo);
    }

    private Instrumento valido() {
        return new Instrumento("Megger", "Fluke 1550C", "A123", LocalDate.now().plusDays(30));
    }

    private ResponseStatusException error(Executable accion) {
        return assertThrows(ResponseStatusException.class, accion);
    }

    @Test
    void crear_guarda_el_instrumento_y_borra_el_id() {
        Instrumento i = valido();
        i.setId(9L);
        when(repo.save(any(Instrumento.class))).thenAnswer(a -> a.getArgument(0));
        Instrumento r = servicio.crear(i);
        assertNull(r.getId());
    }

    @Test
    void crear_sin_nombre_da_error_400() {
        Instrumento i = valido();
        i.setNombre("");
        ResponseStatusException e = error(() -> servicio.crear(i));
        assertEquals(400, e.getStatusCode().value());
        assertEquals("Ingresa el nombre", e.getReason());
    }

    @Test
    void crear_sin_marca_y_modelo_da_error_400() {
        Instrumento i = valido();
        i.setMarcaModelo(" ");
        assertEquals("Ingresa la marca y modelo", error(() -> servicio.crear(i)).getReason());
    }

    @Test
    void crear_sin_numero_de_serie_da_error_400() {
        Instrumento i = valido();
        i.setNroSerie(null);
        assertEquals("Ingresa el número de serie", error(() -> servicio.crear(i)).getReason());
    }

    @Test
    void crear_sin_vencimiento_da_error_400() {
        Instrumento i = valido();
        i.setVencimientoCalibracion(null);
        assertEquals("Ingresa el vencimiento de la calibración", error(() -> servicio.crear(i)).getReason());
    }

    @Test
    void crear_con_texto_muy_corto_da_error_400() {
        Instrumento i = valido();
        i.setNombre("a");
        assertEquals("Debe tener al menos 2 caracteres", error(() -> servicio.crear(i)).getReason());
    }

    @Test
    void crear_con_texto_muy_largo_da_error_400() {
        Instrumento i = valido();
        i.setNombre("a".repeat(201));
        assertEquals("Máximo 200 caracteres", error(() -> servicio.crear(i)).getReason());
    }

    @Test
    void actualizar_existente_usa_el_id_recibido() {
        when(repo.existsById(1L)).thenReturn(true);
        when(repo.save(any(Instrumento.class))).thenAnswer(a -> a.getArgument(0));
        Instrumento r = servicio.actualizar(1L, valido());
        assertEquals(1L, r.getId());
    }

    @Test
    void actualizar_inexistente_da_error_404() {
        when(repo.existsById(9L)).thenReturn(false);
        ResponseStatusException e = error(() -> servicio.actualizar(9L, valido()));
        assertEquals(404, e.getStatusCode().value());
        assertEquals("Instrumento no encontrado", e.getReason());
    }

    @Test
    void actualizar_con_datos_invalidos_da_error_400() {
        when(repo.existsById(1L)).thenReturn(true);
        Instrumento i = valido();
        i.setNombre("");
        assertEquals(400, error(() -> servicio.actualizar(1L, i)).getStatusCode().value());
    }

    @Test
    void calibracion_vigente() {
        Instrumento i = valido();
        i.setId(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(i));
        EstadoCalibracion estado = servicio.calibracion(1L);
        assertTrue(estado.vigente());
        assertEquals("Calibración vigente", estado.mensaje());
        assertEquals("Megger", estado.nombre());
    }

    @Test
    void calibracion_vencida() {
        Instrumento i = valido();
        i.setId(1L);
        i.setVencimientoCalibracion(LocalDate.now().minusDays(1));
        when(repo.findById(1L)).thenReturn(Optional.of(i));
        EstadoCalibracion estado = servicio.calibracion(1L);
        assertFalse(estado.vigente());
        assertTrue(estado.mensaje().startsWith("Calibración vencida el"));
    }

    @Test
    void calibracion_de_instrumento_inexistente_da_error_404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.calibracion(9L)).getStatusCode().value());
    }
}