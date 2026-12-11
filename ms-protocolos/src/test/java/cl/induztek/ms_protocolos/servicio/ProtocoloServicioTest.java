package cl.induztek.ms_protocolos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.induztek.ms_protocolos.cliente.EquiposCliente;
import cl.induztek.ms_protocolos.cliente.PruebasCliente;
import cl.induztek.ms_protocolos.modelo.EdicionProtocolo;
import cl.induztek.ms_protocolos.modelo.NuevoProtocolo;
import cl.induztek.ms_protocolos.modelo.Protocolo;
import cl.induztek.ms_protocolos.modelo.ResultadoGlobal;
import cl.induztek.ms_protocolos.modelo.SolicitudAccion;
import cl.induztek.ms_protocolos.repositorio.ProtocoloRepositorio;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ProtocoloServicioTest {

    @Mock
    ProtocoloRepositorio repo;

    @Mock
    EquiposCliente equipos;

    @Mock
    PruebasCliente pruebas;

    ProtocoloServicio servicio;

    @BeforeEach
    void iniciar() {
        servicio = new ProtocoloServicio(repo, equipos, pruebas);
    }

    private Protocolo protocolo(String estado) {
        Protocolo p = new Protocolo("PT-2026-0001", 1L, 2L, LocalDateTime.now(), 20.0, 50.0, estado);
        p.setId(1L);
        return p;
    }

    private int codigo(Executable accion) {
        return assertThrows(ResponseStatusException.class, accion).getStatusCode().value();
    }

    @Test
    void listar_sin_equipo_devuelve_todos() {
        when(repo.findAll()).thenReturn(List.of(protocolo("BORRADOR"), protocolo("FORMALIZADO")));
        assertEquals(2, servicio.listar(null, "TECNICO").size());
    }

    @Test
    void listar_por_equipo_usa_el_repositorio_ordenado() {
        when(repo.findByEquipoIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(protocolo("BORRADOR")));
        assertEquals(1, servicio.listar(1L, "TECNICO").size());
    }

    @Test
    void listar_para_cliente_oculta_los_borradores() {
        when(repo.findAll()).thenReturn(List.of(protocolo("BORRADOR"), protocolo("FORMALIZADO")));
        List<Protocolo> lista = servicio.listar(null, "CLIENTE");
        assertEquals(1, lista.size());
        assertEquals("FORMALIZADO", lista.get(0).getEstado());
    }

    @Test
    void buscar_inexistente_da_error_404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, codigo(() -> servicio.buscar(9L)));
    }

    @Test
    void acciones_del_ingeniero_sobre_un_protocolo_registrado() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("REGISTRADO_EN_TERRENO")));
        assertTrue(servicio.acciones(1L, "INGENIERO").contains("FORMALIZAR"));
    }

    @Test
    void crear_asigna_el_siguiente_numero_libre_y_estado_borrador() {
        when(equipos.existe(1L)).thenReturn(true);
        when(repo.count()).thenReturn(0L);
        when(repo.existsByNumero(anyString())).thenReturn(true, false);
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.crear(new NuevoProtocolo(1L, 2L, "TECNICO", 20.0, 50.0));
        assertEquals("BORRADOR", r.getEstado());
        assertTrue(r.getNumero().endsWith("-0002"));
    }

    @Test
    void crear_con_rol_cliente_da_error_403() {
        assertEquals(403, codigo(() -> servicio.crear(new NuevoProtocolo(1L, 2L, "CLIENTE", 20.0, 50.0))));
    }

    @Test
    void crear_sin_equipo_o_sin_tecnico_da_error_400() {
        assertEquals(400, codigo(() -> servicio.crear(new NuevoProtocolo(null, 2L, "TECNICO", 20.0, 50.0))));
        assertEquals(400, codigo(() -> servicio.crear(new NuevoProtocolo(1L, null, "TECNICO", 20.0, 50.0))));
    }

    @Test
    void crear_con_temperatura_o_humedad_invalida_da_error_400() {
        assertEquals(400, codigo(() -> servicio.crear(new NuevoProtocolo(1L, 2L, "TECNICO", 99.0, 50.0))));
        assertEquals(400, codigo(() -> servicio.crear(new NuevoProtocolo(1L, 2L, "TECNICO", 20.0, 150.0))));
    }

    @Test
    void crear_con_equipo_inexistente_da_error_400() {
        when(equipos.existe(1L)).thenReturn(false);
        assertEquals(400, codigo(() -> servicio.crear(new NuevoProtocolo(1L, 2L, "TECNICO", 20.0, 50.0))));
    }

    @Test
    void editar_como_creador_cambia_temperatura_y_humedad() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.editar(1L, new EdicionProtocolo(2L, "TECNICO", 22.0, 55.0));
        assertEquals(22.0, r.getTemperatura());
        assertEquals(55.0, r.getHumedad());
    }

    @Test
    void editar_un_protocolo_ajeno_siendo_tecnico_da_error_403() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        assertEquals(403, codigo(() -> servicio.editar(1L, new EdicionProtocolo(9L, "TECNICO", 22.0, 55.0))));
    }

    @Test
    void editar_con_humedad_invalida_da_error_400() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        assertEquals(400, codigo(() -> servicio.editar(1L, new EdicionProtocolo(2L, "TECNICO", 22.0, 150.0))));
    }

    @Test
    void cambiar_estado_sin_accion_o_sin_permiso_da_error_403() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        assertEquals(403, codigo(() -> servicio.cambiarEstado(1L, new SolicitudAccion(null, 1L, "TECNICO", null))));
        assertEquals(403, codigo(() -> servicio.cambiarEstado(1L, new SolicitudAccion("FORMALIZAR", 1L, "TECNICO", null))));
    }

    @Test
    void registrar_en_terreno_sin_pruebas_da_error_400() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        when(pruebas.cantidadRealizadas(1L)).thenReturn(0L);
        assertEquals(400, codigo(() -> servicio.cambiarEstado(1L, new SolicitudAccion("REGISTRAR_EN_TERRENO", 2L, "TECNICO", null))));
    }

    @Test
    void registrar_en_terreno_con_pruebas_cambia_el_estado() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        when(pruebas.cantidadRealizadas(1L)).thenReturn(2L);
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.cambiarEstado(1L, new SolicitudAccion("REGISTRAR_EN_TERRENO", 2L, "TECNICO", null));
        assertEquals("REGISTRADO_EN_TERRENO", r.getEstado());
    }

    @Test
    void formalizar_guarda_quien_y_cuando() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("REGISTRADO_EN_TERRENO")));
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.cambiarEstado(1L, new SolicitudAccion("FORMALIZAR", 5L, "INGENIERO", null));
        assertEquals("FORMALIZADO", r.getEstado());
        assertEquals(5L, r.getFormalizadoPorId());
        assertNotNull(r.getFechaFormalizacion());
    }

    @Test
    void observar_con_motivo_guarda_el_motivo() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("REGISTRADO_EN_TERRENO")));
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.cambiarEstado(1L, new SolicitudAccion("OBSERVAR", 5L, "INGENIERO", "  Falta una medicion  "));
        assertEquals("OBSERVADO", r.getEstado());
        assertEquals("Falta una medicion", r.getMotivo());
    }

    @Test
    void observar_sin_motivo_da_error_400() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("REGISTRADO_EN_TERRENO")));
        assertEquals(400, codigo(() -> servicio.cambiarEstado(1L, new SolicitudAccion("OBSERVAR", 5L, "INGENIERO", ""))));
    }

    @Test
    void anular_con_motivo_cambia_el_estado() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        Protocolo r = servicio.cambiarEstado(1L, new SolicitudAccion("ANULAR", 5L, "INGENIERO", "Equipo equivocado"));
        assertEquals("ANULADO", r.getEstado());
        assertEquals("Equipo equivocado", r.getMotivo());
    }

    @Test
    void anular_sin_motivo_da_error_400() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        assertEquals(400, codigo(() -> servicio.cambiarEstado(1L, new SolicitudAccion("ANULAR", 5L, "INGENIERO", null))));
    }

    @Test
    void actualizar_resultado_guarda_el_resultado_global() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("BORRADOR")));
        when(repo.save(any(Protocolo.class))).thenAnswer(a -> a.getArgument(0));
        assertEquals("APROBADO", servicio.actualizarResultado(1L, new ResultadoGlobal("APROBADO")).getResultadoGlobal());
    }

    @Test
    void eliminar_un_borrador_lo_borra() {
        Protocolo p = protocolo("BORRADOR");
        when(repo.findById(1L)).thenReturn(Optional.of(p));
        servicio.eliminar(1L);
        verify(repo).delete(p);
    }

    @Test
    void eliminar_un_protocolo_que_no_es_borrador_da_error_409() {
        when(repo.findById(1L)).thenReturn(Optional.of(protocolo("FORMALIZADO")));
        assertEquals(409, codigo(() -> servicio.eliminar(1L)));
    }
}