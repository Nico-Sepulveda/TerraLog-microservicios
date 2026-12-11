package cl.induztek.ms_pruebas.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.induztek.ms_pruebas.dominio.TipoPrueba;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidacionesPruebaTest {

    @Test
    void numero_obligatorio_y_valido() {
        assertEquals("Campo obligatorio", ValidacionesPrueba.validarNumero(null, 0, 10, "kV"));
        assertEquals("Ingresa un número válido", ValidacionesPrueba.validarNumero(Double.NaN, 0, 10, "kV"));
        assertEquals("Ingresa un número válido", ValidacionesPrueba.validarNumero(Double.POSITIVE_INFINITY, 0, 10, "kV"));
        assertNull(ValidacionesPrueba.validarNumero(5.0, 0, 10, "kV"));
    }

    @Test
    void numero_fuera_de_rango_muestra_los_limites() {
        assertEquals("Debe estar entre 0.1 y 15 kV", ValidacionesPrueba.validarNumero(0.0, 0.1, 15.0, "kV"));
        assertEquals("Debe estar entre 1 y 1000", ValidacionesPrueba.validarNumero(0.0, 1.0, 1000.0, ""));
    }

    @Test
    void opera_por_defecto_si_no_se_indica() {
        assertTrue(ValidacionesPrueba.opera(null));
        assertTrue(ValidacionesPrueba.opera(new HashMap<>()));
        assertTrue(ValidacionesPrueba.opera(Map.of("opera", 1.0)));
        assertFalse(ValidacionesPrueba.opera(Map.of("opera", 0.0)));
    }

    @Test
    void valores_completos_no_dan_error() {
        Map<String, Double> valores = Map.of("relacionTeorica", 100.0, "relacionMedida", 100.4, "posicion", 1.0);
        assertNull(ValidacionesPrueba.validarValores(TipoPrueba.TTR, valores));
    }

    @Test
    void valores_faltantes_indican_el_campo() {
        assertEquals("Relación teórica: Campo obligatorio", ValidacionesPrueba.validarValores(TipoPrueba.TTR, new HashMap<>()));
        assertEquals("Relación teórica: Campo obligatorio", ValidacionesPrueba.validarValores(TipoPrueba.TTR, null));
    }

    @Test
    void rele_que_no_opera_no_exige_medidas_de_operacion() {
        Map<String, Double> valores = Map.of("ajuste", 5.0, "tiempoEsperado", 100.0, "opera", 0.0);
        assertNull(ValidacionesPrueba.validarValores(TipoPrueba.OPERACION_RELE, valores));
    }

    @Test
    void motivo_obligatorio_corto_y_largo() {
        assertEquals("Escribe el motivo", ValidacionesPrueba.validarMotivo(null));
        assertEquals("Explícalo con al menos 5 caracteres", ValidacionesPrueba.validarMotivo("abc"));
        assertEquals("Máximo 200 caracteres", ValidacionesPrueba.validarMotivo("a".repeat(201)));
        assertNull(ValidacionesPrueba.validarMotivo("Equipo energizado"));
    }

    @Test
    void comentario_es_opcional_con_maximo() {
        assertNull(ValidacionesPrueba.validarComentario(null));
        assertNull(ValidacionesPrueba.validarComentario("ok"));
        assertEquals("Máximo 200 caracteres", ValidacionesPrueba.validarComentario("a".repeat(201)));
    }

    @Test
    void solo_borrador_y_observado_admiten_pruebas() {
        assertTrue(ValidacionesPrueba.estadoAdmitePruebas("BORRADOR"));
        assertTrue(ValidacionesPrueba.estadoAdmitePruebas("OBSERVADO"));
        assertFalse(ValidacionesPrueba.estadoAdmitePruebas("FORMALIZADO"));
    }
}