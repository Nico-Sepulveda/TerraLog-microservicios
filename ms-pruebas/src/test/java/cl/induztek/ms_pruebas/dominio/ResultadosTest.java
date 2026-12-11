package cl.induztek.ms_pruebas.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResultadosTest {

    private Resultado aislacion(double lectura1, double lectura10) {
        return Resultados.calcular(TipoPrueba.AISLACION_10_MIN,
                Map.of("lectura1", lectura1, "lectura10", lectura10, "tension", 5.0), null).resultado();
    }

    private Resultado ttr(double medida) {
        return Resultados.calcular(TipoPrueba.TTR,
                Map.of("relacionTeorica", 100.0, "relacionMedida", medida, "posicion", 1.0), null).resultado();
    }

    private Resultado contactos(double polo1, Double maximo) {
        return Resultados.calcular(TipoPrueba.CONTACTOS,
                Map.of("polo1", polo1, "polo2", 10.0, "polo3", 10.0), maximo).resultado();
    }

    private Resultado rele(double medido) {
        return Resultados.calcular(TipoPrueba.OPERACION_RELE,
                Map.of("tiempoEsperado", 100.0, "tiempoMedido", medido), null).resultado();
    }

    @Test
    void indice_de_polarizacion_se_calcula_y_se_clasifica() {
        ResultadoPrueba r = Resultados.calcular(TipoPrueba.AISLACION_10_MIN,
                Map.of("lectura1", 1000.0, "lectura10", 1600.0, "tension", 5.0), null);
        assertEquals(Resultado.OBSERVADO, r.resultado());
        assertEquals("ip", r.calculados().get(0).clave());
        assertEquals(1.6, r.calculados().get(0).valor(), 0.001);
        assertEquals(Resultado.APROBADO, aislacion(12500.0, 31250.0));
        assertEquals(Resultado.RECHAZADO, aislacion(1000.0, 900.0));
        assertEquals(Resultado.RECHAZADO, aislacion(50.0, 200.0));
    }

    @Test
    void aislacion_de_un_minuto_rechaza_bajo_100() {
        assertEquals(Resultado.RECHAZADO,
                Resultados.calcular(TipoPrueba.AISLACION_1_MIN, Map.of("lectura1", 50.0, "tension", 5.0), null).resultado());
        assertEquals(Resultado.APROBADO,
                Resultados.calcular(TipoPrueba.AISLACION_1_MIN, Map.of("lectura1", 500.0, "tension", 5.0), null).resultado());
    }

    @Test
    void error_de_ttr_se_clasifica_segun_los_limites() {
        assertEquals(Resultado.APROBADO, ttr(100.4));
        assertEquals(Resultado.OBSERVADO, ttr(100.8));
        assertEquals(Resultado.RECHAZADO, ttr(102.0));
    }

    @Test
    void devanados_no_tienen_resultado_automatico() {
        ResultadoPrueba r = Resultados.calcular(TipoPrueba.DEVANADOS,
                Map.of("faseA", 1.0, "faseB", 1.0, "faseC", 1.0), null);
        assertNull(r.resultado());
        assertTrue(r.calculados().isEmpty());
    }

    @Test
    void contactos_se_comparan_con_el_maximo_de_placa() {
        assertEquals(Resultado.APROBADO, contactos(60.0, 60.0));
        assertEquals(Resultado.OBSERVADO, contactos(70.0, 60.0));
        assertEquals(Resultado.RECHAZADO, contactos(80.0, 60.0));
    }

    @Test
    void contactos_sin_maximo_valido_no_tienen_resultado() {
        assertNull(contactos(60.0, null));
        assertNull(contactos(60.0, 0.0));
    }

    @Test
    void rele_que_no_opera_queda_rechazado() {
        ResultadoPrueba r = Resultados.calcular(TipoPrueba.OPERACION_RELE, Map.of("opera", 0.0), null);
        assertEquals(Resultado.RECHAZADO, r.resultado());
    }

    @Test
    void tiempo_del_rele_se_clasifica_segun_la_diferencia() {
        assertEquals(Resultado.APROBADO, rele(104.0));
        assertEquals(Resultado.OBSERVADO, rele(108.0));
        assertEquals(Resultado.RECHAZADO, rele(120.0));
    }

    @Test
    void resultado_desde_texto_y_peor_resultado() {
        assertEquals(Resultado.APROBADO, Resultado.desde("APROBADO"));
        assertNull(Resultado.desde("otro"));
        assertEquals(Resultado.RECHAZADO, Resultado.peor(List.of(Resultado.APROBADO, Resultado.RECHAZADO, Resultado.OBSERVADO)));
        assertNull(Resultado.peor(List.of()));
        assertEquals(2, Resultado.RECHAZADO.getGravedad());
    }

    @Test
    void tipo_de_prueba_desde_texto_y_sus_campos() {
        assertEquals(TipoPrueba.TTR, TipoPrueba.desde("TTR"));
        assertNull(TipoPrueba.desde("otro"));
        assertEquals(3, TipoPrueba.TTR.getCampos().size());
        assertEquals(4, TipoPrueba.OPERACION_RELE.getCampos().size());
        assertTrue(TipoPrueba.TTR.getNombre().startsWith("Relación"));
    }
}