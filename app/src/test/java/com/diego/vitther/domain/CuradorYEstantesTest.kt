package com.diego.vitther.domain

import com.diego.vitther.data.remote.api.parsearSugerenciaIaJson
import com.diego.vitther.ui.parsearCodigoExposicion
import com.diego.vitther.ui.screens.coleccion.formatearUbicacionEstante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuradorYEstantesTest {

    @Test
    fun `parsearSugerenciaIaJson decodifica json limpio correctamente`() {
        val raw = """
            {
              "nombre": "Guts Berserker Armor",
              "franquicia": "Berserk",
              "linea": "Threezero 1/6",
              "edicionLimitada": true,
              "valorEstimadoMxn": 6800,
              "notaCuratorial": "Armadura maldita esculpida en escala de exhibición.",
              "confianza": "alta"
            }
        """.trimIndent()

        val sug = parsearSugerenciaIaJson(raw)
        assertEquals("Guts Berserker Armor", sug.nombre)
        assertEquals("Berserk", sug.franquicia)
        assertEquals("Threezero 1/6", sug.linea)
        assertTrue(sug.edicionLimitada)
        assertEquals(6800, sug.valorEstimadoMxn)
        assertEquals("alta", sug.confianza)
        assertEquals("Gemini Vision", sug.fuente)
    }

    @Test
    fun `parsearSugerenciaIaJson limpia bloques markdown y texto envolvente`() {
        val raw = """
            Aquí tienes el análisis de la figura:
            ```json
            {
              "nombre": "Link Tears of the Kingdom",
              "franquicia": "The Legend of Zelda",
              "linea": "Figma DX",
              "edicionLimitada": false,
              "valorEstimadoMxn": 2450,
              "notaCuratorial": "Guerrero de Hyrule con brazo zonai luminoso.",
              "confianza": "media"
            }
            ```
        """.trimIndent()

        val sug = parsearSugerenciaIaJson(raw, fuente = "Gemini Test")
        assertEquals("Link Tears of the Kingdom", sug.nombre)
        assertEquals("The Legend of Zelda", sug.franquicia)
        assertEquals("Gemini Test", sug.fuente)
    }

    @Test
    fun `formatearUbicacionEstante convierte indices base cero en ubicacion legible`() {
        assertEquals(
            "Vitrina Sala · Piso 2 · Pos 3",
            formatearUbicacionEstante("  Vitrina Sala ", pisoCero = 1, columnaCero = 2)
        )
    }

    @Test
    fun `parsearCodigoExposicion extrae codigo desde query web, ruta expo o texto directo`() {
        assertEquals(
            "VTH-1234",
            parsearCodigoExposicion("https://diegohdz3.github.io/VITTHER_/?codigo=vth-1234")
        )
        assertEquals(
            "VTH-1234",
            parsearCodigoExposicion("https://vitther.app/expo/VTH-1234?ref=share")
        )
        assertEquals(
            "VTH-9A2B",
            parsearCodigoExposicion("  vth-9a2b  ")
        )
    }
}
