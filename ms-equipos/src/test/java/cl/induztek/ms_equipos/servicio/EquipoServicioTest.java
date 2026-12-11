package cl.induztek.ms_equipos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cl.induztek.ms_equipos.cliente.ClientesClient;
import cl.induztek.ms_equipos.cliente.InstalacionDto;
import cl.induztek.ms_equipos.modelo.Equipo;
import cl.induztek.ms_equipos.repositorio.EquipoRepositorio;
import feign.FeignException;
import feign.Request;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EquipoServicioTest {

    @Mock
    EquipoRepositorio repo;

    @Mock
    ClientesClient clientes;

    @TempDir
    Path carpeta;

    EquipoServicio servicio;

    @BeforeEach
    void iniciar() {
        servicio = new EquipoServicio(repo, clientes, carpeta.toString());
    }

    private Request peticion() {
        return Request.create(Request.HttpMethod.GET, "/instalaciones/1", Map.of(), null, StandardCharsets.UTF_8, null);
    }

    private FeignException.NotFound noEncontrado() {
        return new FeignException.NotFound("no", peticion(), null, Map.of());
    }

    private FeignException.InternalServerError caido() {
        return new FeignException.InternalServerError("caido", peticion(), null, Map.of());
    }

    private Equipo valido() {
        return new Equipo(1L, "TR-01", "TRANSFORMADOR", "ABB", "S1", 2020, "placa", null);
    }

    private InstalacionDto instalacion() {
        return new InstalacionDto(1L, 1L, "Planta", "Maipu", null);
    }

    private ResponseStatusException error(Executable accion) {
        return assertThrows(ResponseStatusException.class, accion);
    }

    @Test
    void crear_guarda_el_equipo_sin_id_ni_foto() {
        Equipo e = valido();
        e.setId(9L);
        e.setRutaFotoPlaca("x.jpg");
        when(clientes.instalacion(1L)).thenReturn(instalacion());
        when(repo.findByInstalacionId(1L)).thenReturn(List.of());
        when(repo.save(any(Equipo.class))).thenAnswer(a -> a.getArgument(0));
        Equipo r = servicio.crear(e);
        assertNull(r.getId());
        assertNull(r.getRutaFotoPlaca());
    }

    @Test
    void crear_sin_instalacion_da_error_400() {
        Equipo e = valido();
        e.setInstalacionId(null);
        ResponseStatusException ex = error(() -> servicio.crear(e));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals("Selecciona la instalación", ex.getReason());
    }

    @Test
    void crear_con_instalacion_inexistente_da_error_400() {
        when(clientes.instalacion(1L)).thenThrow(noEncontrado());
        assertEquals("La instalación no existe", error(() -> servicio.crear(valido())).getReason());
    }

    @Test
    void crear_con_ms_clientes_caido_da_error_503() {
        when(clientes.instalacion(1L)).thenThrow(caido());
        assertEquals(503, error(() -> servicio.crear(valido())).getStatusCode().value());
    }

    @Test
    void crear_con_tag_repetido_da_error_400() {
        Equipo otro = valido();
        otro.setId(7L);
        when(clientes.instalacion(1L)).thenReturn(instalacion());
        when(repo.findByInstalacionId(1L)).thenReturn(List.of(otro));
        assertEquals("Ya existe un equipo con ese TAG en la instalación", error(() -> servicio.crear(valido())).getReason());
    }

    @Test
    void crear_interruptor_sin_maximo_de_contactos_da_error_400() {
        Equipo e = valido();
        e.setTipo("INTERRUPTOR");
        when(clientes.instalacion(1L)).thenReturn(instalacion());
        when(repo.findByInstalacionId(1L)).thenReturn(List.of());
        assertEquals("Campo obligatorio", error(() -> servicio.crear(e)).getReason());
    }

    @Test
    void actualizar_conserva_la_foto_y_usa_el_id_recibido() {
        Equipo actual = valido();
        actual.setId(1L);
        actual.setRutaFotoPlaca("equipo-1.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(actual));
        when(clientes.instalacion(1L)).thenReturn(instalacion());
        when(repo.findByInstalacionId(1L)).thenReturn(List.of(actual));
        when(repo.save(any(Equipo.class))).thenAnswer(a -> a.getArgument(0));
        Equipo r = servicio.actualizar(1L, valido());
        assertEquals(1L, r.getId());
        assertEquals("equipo-1.jpg", r.getRutaFotoPlaca());
    }

    @Test
    void actualizar_inexistente_da_error_404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.actualizar(9L, valido())).getStatusCode().value());
    }

    @Test
    void equipos_de_un_cliente_se_buscan_por_sus_instalaciones() {
        when(clientes.instalacionesDeCliente(1L)).thenReturn(List.of(
                new InstalacionDto(5L, 1L, "A", "M", null),
                new InstalacionDto(6L, 1L, "B", "M", null)));
        when(repo.findByInstalacionIdIn(List.of(5L, 6L))).thenReturn(List.of(valido()));
        assertEquals(1, servicio.deCliente(1L).size());
    }

    @Test
    void equipos_de_un_cliente_con_ms_clientes_caido_da_error_503() {
        when(clientes.instalacionesDeCliente(1L)).thenThrow(caido());
        assertEquals(503, error(() -> servicio.deCliente(1L)).getStatusCode().value());
    }

    @Test
    void guardar_foto_la_copia_a_la_carpeta_y_registra_el_nombre() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(valido()));
        when(repo.save(any(Equipo.class))).thenAnswer(a -> a.getArgument(0));
        MockMultipartFile foto = new MockMultipartFile("foto", "placa.png", "image/png", new byte[] {1, 2, 3});
        Equipo r = servicio.guardarFoto(1L, foto);
        assertEquals("equipo-1.png", r.getRutaFotoPlaca());
        assertTrue(Files.exists(carpeta.resolve("equipo-1.png")));
    }

    @Test
    void guardar_foto_sin_extension_usa_jpg() throws Exception {
        when(repo.findById(1L)).thenReturn(Optional.of(valido()));
        when(repo.save(any(Equipo.class))).thenAnswer(a -> a.getArgument(0));
        MockMultipartFile foto = new MockMultipartFile("foto", "placa", "image/jpeg", new byte[] {1});
        assertEquals("equipo-1.jpg", servicio.guardarFoto(1L, foto).getRutaFotoPlaca());
    }

    @Test
    void guardar_foto_vacia_da_error_400() {
        when(repo.findById(1L)).thenReturn(Optional.of(valido()));
        MockMultipartFile foto = new MockMultipartFile("foto", "placa.png", "image/png", new byte[0]);
        assertEquals(400, error(() -> servicio.guardarFoto(1L, foto)).getStatusCode().value());
    }

    @Test
    void guardar_foto_de_equipo_inexistente_da_error_404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        MockMultipartFile foto = new MockMultipartFile("foto", "placa.png", "image/png", new byte[] {1});
        assertEquals(404, error(() -> servicio.guardarFoto(9L, foto)).getStatusCode().value());
    }

    @Test
    void ruta_de_la_foto_apunta_a_la_carpeta_configurada() {
        Equipo e = valido();
        e.setRutaFotoPlaca("equipo-1.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(e));
        assertEquals(carpeta.resolve("equipo-1.jpg"), servicio.rutaFoto(1L));
    }

    @Test
    void ruta_de_equipo_sin_foto_da_error_404() {
        when(repo.findById(1L)).thenReturn(Optional.of(valido()));
        assertEquals(404, error(() -> servicio.rutaFoto(1L)).getStatusCode().value());
    }

    @Test
    void ruta_de_equipo_inexistente_da_error_404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertEquals(404, error(() -> servicio.rutaFoto(9L)).getStatusCode().value());
    }
}