package mx.edu.utez.fuerzag

import mx.edu.utez.fuerzag.domain.model.ConfigSensibilidad
import mx.edu.utez.fuerzag.domain.model.LecturaAceleracion
import mx.edu.utez.fuerzag.presentation.viewmodel.DetectorUmbral
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias del cálculo de fuerza G y del detector anti-duplicados.
 *
 * @author Gerardo García Rodríguez
 */
class FuerzaGTest {

    @Test
    fun magnitud_usa_formula_pitagorica() {
        // √(3² + 4² + 12²) = √169 = 13
        assertEquals(13.0, LecturaAceleracion.calcularMagnitud(3f, 4f, 12f), 1e-6)
    }

    @Test
    fun en_reposo_la_fuerza_es_un_g() {
        val l = LecturaAceleracion(0f, 0f, 9.80665f, 0)
        assertEquals(1.0, l.fuerzaG, 1e-4)
    }

    @Test
    fun detector_genera_un_solo_evento_mientras_sigue_arriba_del_umbral() {
        val d = DetectorUmbral(histeresis = 1.0, cooldownMs = 0)
        assertTrue(d.evaluar(20.0, 15.0, 0))
        assertFalse(d.evaluar(22.0, 15.0, 20))
        assertFalse(d.evaluar(18.0, 15.0, 40))
    }

    @Test
    fun detector_se_rearma_al_volver_a_la_normalidad() {
        val d = DetectorUmbral(histeresis = 1.0, cooldownMs = 0)
        assertTrue(d.evaluar(20.0, 15.0, 0))
        assertFalse(d.evaluar(14.5, 15.0, 20))   // dentro de la histéresis: sigue desarmado
        assertFalse(d.evaluar(16.0, 15.0, 40))
        assertFalse(d.evaluar(9.8, 15.0, 60))    // normal: se rearma
        assertTrue(d.evaluar(17.0, 15.0, 80))    // nuevo evento
    }

    @Test
    fun detector_respeta_el_cooldown() {
        val d = DetectorUmbral(histeresis = 1.0, cooldownMs = 1000)
        assertTrue(d.evaluar(20.0, 15.0, 0))
        assertFalse(d.evaluar(9.8, 15.0, 100))
        assertFalse(d.evaluar(20.0, 15.0, 500))  // muy pronto
        assertTrue(d.evaluar(20.0, 15.0, 1200))
    }

    @Test
    fun umbral_se_ajusta_al_rango_y_al_paso() {
        assertEquals(10f, ConfigSensibilidad.ajustar(2f))
        assertEquals(40f, ConfigSensibilidad.ajustar(99f))
        assertEquals(15.5f, ConfigSensibilidad.ajustar(15.4f))
    }
}
