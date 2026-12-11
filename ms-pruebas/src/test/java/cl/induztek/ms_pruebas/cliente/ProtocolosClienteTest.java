package cl.induztek.ms_pruebas.cliente;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cl.induztek.ms_pruebas.config.WebClientConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

class ProtocolosClienteTest {

    private WebClient respondiendo(ClientResponse respuesta) {
        return WebClient.builder().baseUrl("http://localhost").exchangeFunction(peticion -> Mono.just(respuesta)).build();
    }

    private ClientResponse estado(HttpStatus estado) {
        return ClientResponse.create(estado).build();
    }

    @Test
    void obtener_devuelve_el_protocolo() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK).header("Content-Type", "application/json")
                .body("{\"id\":1,\"numero\":\"PT-1\",\"estado\":\"BORRADOR\",\"equipoId\":1,\"otro\":\"x\"}").build();
        ProtocolosCliente cliente = new ProtocolosCliente(respondiendo(respuesta));
        ProtocoloDto dto = cliente.obtener(1L);
        assertEquals("BORRADOR", dto.estado());
        assertEquals("PT-1", dto.numero());
    }

    @Test
    void obtener_inexistente_devuelve_null() {
        ProtocolosCliente cliente = new ProtocolosCliente(respondiendo(estado(HttpStatus.NOT_FOUND)));
        assertNull(cliente.obtener(9L));
    }

    @Test
    void obtener_con_error_del_servidor_da_503() {
        ProtocolosCliente cliente = new ProtocolosCliente(respondiendo(estado(HttpStatus.INTERNAL_SERVER_ERROR)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> cliente.obtener(1L));
        assertEquals(503, e.getStatusCode().value());
    }

    @Test
    void actualizar_resultado_responde_sin_error() {
        ProtocolosCliente cliente = new ProtocolosCliente(respondiendo(estado(HttpStatus.OK)));
        assertDoesNotThrow(() -> cliente.actualizarResultado(1L, "APROBADO"));
    }

    @Test
    void actualizar_resultado_con_error_del_servidor_da_503() {
        ProtocolosCliente cliente = new ProtocolosCliente(respondiendo(estado(HttpStatus.INTERNAL_SERVER_ERROR)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> cliente.actualizarResultado(1L, "APROBADO"));
        assertEquals(503, e.getStatusCode().value());
    }

    @Test
    void la_configuracion_crea_el_cliente_web() {
        assertNotNull(new WebClientConfig().webClientProtocolos("http://localhost:8085"));
    }
}