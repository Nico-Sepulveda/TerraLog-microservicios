package cl.induztek.ms_protocolos.cliente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.induztek.ms_protocolos.config.WebClientConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

class ClientesHttpTest {

    private WebClient respondiendo(ClientResponse respuesta) {
        return WebClient.builder().baseUrl("http://localhost").exchangeFunction(peticion -> Mono.just(respuesta)).build();
    }

    private ClientResponse estado(HttpStatus estado) {
        return ClientResponse.create(estado).build();
    }

    @Test
    void equipo_existente_responde_true() {
        EquiposCliente cliente = new EquiposCliente(respondiendo(estado(HttpStatus.OK)));
        assertTrue(cliente.existe(1L));
    }

    @Test
    void equipo_inexistente_responde_false() {
        EquiposCliente cliente = new EquiposCliente(respondiendo(estado(HttpStatus.NOT_FOUND)));
        assertFalse(cliente.existe(9L));
    }

    @Test
    void equipos_con_error_del_servidor_da_503() {
        EquiposCliente cliente = new EquiposCliente(respondiendo(estado(HttpStatus.INTERNAL_SERVER_ERROR)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> cliente.existe(1L));
        assertEquals(503, e.getStatusCode().value());
    }

    @Test
    void pruebas_devuelve_la_cantidad_realizada() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK).header("Content-Type", "application/json").body("3").build();
        PruebasCliente cliente = new PruebasCliente(respondiendo(respuesta));
        assertEquals(3L, cliente.cantidadRealizadas(1L));
    }

    @Test
    void pruebas_sin_cuerpo_devuelve_cero() {
        PruebasCliente cliente = new PruebasCliente(respondiendo(estado(HttpStatus.OK)));
        assertEquals(0L, cliente.cantidadRealizadas(1L));
    }

    @Test
    void pruebas_con_error_del_servidor_da_503() {
        PruebasCliente cliente = new PruebasCliente(respondiendo(estado(HttpStatus.INTERNAL_SERVER_ERROR)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> cliente.cantidadRealizadas(1L));
        assertEquals(503, e.getStatusCode().value());
    }

    @Test
    void la_configuracion_crea_los_dos_clientes_web() {
        WebClientConfig config = new WebClientConfig();
        assertNotNull(config.webClientEquipos("http://localhost:8083"));
        assertNotNull(config.webClientPruebas("http://localhost:8086"));
    }
}