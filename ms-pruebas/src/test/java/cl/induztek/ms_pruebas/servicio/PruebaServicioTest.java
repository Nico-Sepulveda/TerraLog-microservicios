package cl.induztek.ms_pruebas.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.induztek.ms_pruebas.cliente.EstadoCalibracionDto;
import cl.induztek.ms_pruebas.cliente.InstrumentosClient;
import cl.induztek.ms_pruebas.cliente.ProtocoloDto;
import cl.induztek.ms_pruebas.cliente.ProtocolosCliente;
import cl.induztek.ms_pruebas.modelo.Medicion;
import cl.induztek.ms_pruebas.modelo.Prueba;
import cl.induztek.ms_pruebas.modelo.PruebaDetalle;
import cl.induztek.ms_pruebas.modelo.SolicitudPrueba;
import cl.induztek.ms_pruebas.repositorio.MedicionRepositorio;
import cl.induztek.ms_pruebas.repositorio.PruebaRepositorio;
import feign.FeignException;
import feign.Request;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PruebaServicioTest {

    @Mock
    PruebaRepositorio pruebas;

    @Mock
    MedicionRepositorio mediciones;

    @Mock
    InstrumentosClient instrumentos;

    @Mock
    ProtocolosCliente protocolos;

    PruebaServicio servicio;

    @BeforeEach
    void iniciar() {
        servicio = new PruebaServicio(pruebas, mediciones, instrumentos, protocolos);
    }

    private ProtocoloDto protocolo(String estado) {
        return new ProtocoloDto(1L, "PT-1", estado, 1L);
    }

    private void protocoloBorrador() {
        when(protocolos.obtener(1L)).thenReturn(protocolo("BORRADOR"));
    }

    private EstadoCalibracionDto calibracion(boolean vigente, String mensaje) {
        return new EstadoCalibracionDto(1L, "Megger", "2027-01-01", vigente, mensaje);
    }

    private Map<String, Double> valoresTtr() {
        return Map.of("relacionTeorica", 100.0, "relacionMedida", 100.4, "posicion", 1.0);
    }

    private SolicitudPrueba solicitud(String tipo, Long instrumentoId, Boolean realizada, String motivo, String comentario, Map<String, Double> valores) {
        return new SolicitudPrueba(1L, tipo, instrumentoId, realizada, motivo, comentario, null, valores);
    }

    private Request peticion() {
        return Request.create(Request.HttpMethod.GET, "/instrumentos/1/calibracion", Map.of(), null, StandardCharsets.UTF_8, null);
    }

    private ResponseStatusException error(Executable accion) {
        return assertThrows(ResponseStatusException.class, accion);
    }

    private void guardarConId() {
        when(pruebas.save(any(Prueba.class))).thenAnswer(a -> {
            Prueba p = a.getArgument(0);
            p.setId(10L);
            return p;
        });
    }

    @Test
    void listar_todas_o_por_protocolo() {
        when(pruebas.findAll()).thenReturn(List.of(new Prueba()));
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of(new Prueba(), new Prueba()));
        assertEquals(1, servicio.listar(null).size());
        assertEquals(2, servicio.listar(1L).size());
    }

    @Test
    void detalle_incluye_las_mediciones() {
        Prueba p = new Prueba();
        when(pruebas.findById(1L)).thenReturn(Optional.of(p));
        when(mediciones.findByPruebaId(1L)).thenReturn(List.of(new Medicion()));
        PruebaDetalle d = servicio.detalle(1L);
        assertSame(p, d.prueba());
        assertEquals(1, d.mediciones().size());
    }

    @Test
    void detalle_inexistente_da_error_404() {
        when(pruebas.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.detalle(9L)).getStatusCode().value());
    }

    @Test
    void cantidad_de_pruebas_realizadas() {
        when(pruebas.countByProtocoloIdAndRealizadaTrue(1L)).thenReturn(2L);
        assertEquals(2L, servicio.cantidadRealizadas(1L));
    }

    @Test
    void registrar_con_tipo_invalido_o_sin_protocolo_da_error_400() {
        assertEquals(400, error(() -> servicio.registrar(solicitud("otro", 1L, true, null, null, valoresTtr()))).getStatusCode().value());
        SolicitudPrueba sinProtocolo = new SolicitudPrueba(null, "TTR", 1L, true, null, null, null, valoresTtr());
        assertEquals("Falta el protocolo", error(() -> servicio.registrar(sinProtocolo)).getReason());
    }

    @Test
    void registrar_en_un_protocolo_inexistente_da_error_400() {
        when(protocolos.obtener(1L)).thenReturn(null);
        assertEquals("El protocolo no existe", error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, valoresTtr()))).getReason());
    }

    @Test
    void registrar_en_un_protocolo_formalizado_da_error_409() {
        when(protocolos.obtener(1L)).thenReturn(protocolo("FORMALIZADO"));
        assertEquals(409, error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, valoresTtr()))).getStatusCode().value());
    }

    @Test
    void registrar_con_comentario_muy_largo_da_error_400() {
        protocoloBorrador();
        assertEquals("Máximo 200 caracteres",
                error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, "a".repeat(201), valoresTtr()))).getReason());
    }

    @Test
    void registrar_con_valores_incompletos_da_error_400() {
        protocoloBorrador();
        assertEquals("Relación teórica: Campo obligatorio",
                error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, Map.of()))).getReason());
    }

    @Test
    void registrar_sin_instrumento_da_error_400() {
        protocoloBorrador();
        assertEquals("Selecciona el instrumento utilizado",
                error(() -> servicio.registrar(solicitud("TTR", null, true, null, null, valoresTtr()))).getReason());
    }

    @Test
    void registrar_con_instrumento_vencido_da_error_400() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenReturn(calibracion(false, "Calibración vencida"));
        assertEquals("Calibración vencida",
                error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, valoresTtr()))).getReason());
    }

    @Test
    void registrar_con_instrumento_inexistente_da_error_400() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenThrow(new FeignException.NotFound("no", peticion(), null, Map.of()));
        assertEquals("El instrumento no existe",
                error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, valoresTtr()))).getReason());
    }

    @Test
    void registrar_con_ms_instrumentos_caido_da_error_503() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenThrow(new FeignException.InternalServerError("caido", peticion(), null, Map.of()));
        assertEquals(503, error(() -> servicio.registrar(solicitud("TTR", 1L, true, null, null, valoresTtr()))).getStatusCode().value());
    }

    @Test
    void registrar_una_prueba_realizada_guarda_mediciones_y_actualiza_el_resultado_global() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenReturn(calibracion(true, "ok"));
        guardarConId();
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of(new Prueba(1L, "TTR", 1L, true, null, "APROBADO", null)));
        when(mediciones.findByPruebaId(10L)).thenReturn(List.of());
        PruebaDetalle d = servicio.registrar(solicitud("TTR", 1L, null, null, null, valoresTtr()));
        assertEquals(10L, d.prueba().getId());
        assertEquals("APROBADO", d.prueba().getResultado());
        verify(mediciones, times(4)).save(any(Medicion.class));
        verify(protocolos).actualizarResultado(1L, "APROBADO");
    }

    @Test
    void registrar_un_rele_que_no_opera_guarda_la_medicion_de_operacion() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenReturn(calibracion(true, "ok"));
        guardarConId();
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of(new Prueba(1L, "OPERACION_RELE", 1L, true, null, "RECHAZADO", null)));
        when(mediciones.findByPruebaId(10L)).thenReturn(List.of());
        Map<String, Double> valores = Map.of("ajuste", 5.0, "tiempoEsperado", 100.0, "opera", 0.0);
        PruebaDetalle d = servicio.registrar(solicitud("OPERACION_RELE", 1L, true, null, null, valores));
        assertEquals("RECHAZADO", d.prueba().getResultado());
        verify(mediciones, times(3)).save(any(Medicion.class));
        verify(protocolos).actualizarResultado(1L, "RECHAZADO");
    }

    @Test
    void registrar_devanados_deja_el_resultado_vacio() {
        protocoloBorrador();
        when(instrumentos.calibracion(1L)).thenReturn(calibracion(true, "ok"));
        guardarConId();
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of());
        when(mediciones.findByPruebaId(10L)).thenReturn(List.of());
        Map<String, Double> valores = Map.of("faseA", 1.0, "faseB", 1.0, "faseC", 1.0);
        PruebaDetalle d = servicio.registrar(solicitud("DEVANADOS", 1L, true, null, null, valores));
        assertNull(d.prueba().getResultado());
        verify(protocolos).actualizarResultado(1L, null);
    }

    @Test
    void registrar_una_prueba_no_realizada_guarda_solo_el_motivo() {
        protocoloBorrador();
        guardarConId();
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of(new Prueba(1L, "TTR", null, false, "x", null, null)));
        when(mediciones.findByPruebaId(10L)).thenReturn(List.of());
        PruebaDetalle d = servicio.registrar(solicitud("TTR", 1L, false, "  Equipo energizado  ", null, null));
        assertFalse(d.prueba().isRealizada());
        assertEquals("Equipo energizado", d.prueba().getMotivoNoRealizada());
        assertNull(d.prueba().getInstrumentoId());
        verify(mediciones, never()).save(any(Medicion.class));
        verify(protocolos).actualizarResultado(1L, null);
    }

    @Test
    void registrar_una_prueba_no_realizada_sin_motivo_da_error_400() {
        protocoloBorrador();
        assertEquals("Escribe el motivo",
                error(() -> servicio.registrar(solicitud("TTR", 1L, false, "", null, null))).getReason());
    }

    @Test
    void actualizar_comentario_guarda_el_texto() {
        Prueba p = new Prueba(1L, "TTR", 1L, true, null, "APROBADO", null);
        when(pruebas.findById(1L)).thenReturn(Optional.of(p));
        protocoloBorrador();
        when(pruebas.save(any(Prueba.class))).thenAnswer(a -> a.getArgument(0));
        assertEquals("Revisar en 6 meses", servicio.actualizarComentario(1L, "Revisar en 6 meses").getComentario());
    }

    @Test
    void actualizar_comentario_muy_largo_o_de_prueba_inexistente_da_error() {
        assertEquals(400, error(() -> servicio.actualizarComentario(1L, "a".repeat(201))).getStatusCode().value());
        when(pruebas.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.actualizarComentario(9L, "ok")).getStatusCode().value());
    }

    @Test
    void eliminar_borra_las_mediciones_la_prueba_y_recalcula() {
        Prueba p = new Prueba(1L, "TTR", 1L, true, null, "APROBADO", null);
        when(pruebas.findById(1L)).thenReturn(Optional.of(p));
        protocoloBorrador();
        when(pruebas.findByProtocoloId(1L)).thenReturn(List.of());
        servicio.eliminar(1L);
        verify(mediciones).deleteByPruebaId(1L);
        verify(pruebas).delete(p);
        verify(protocolos).actualizarResultado(1L, null);
    }

    @Test
    void eliminar_inexistente_da_error_404() {
        when(pruebas.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.eliminar(9L)).getStatusCode().value());
    }
}