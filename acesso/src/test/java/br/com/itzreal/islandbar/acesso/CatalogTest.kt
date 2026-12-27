package br.com.itzreal.islandbar.acesso

import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private val personal = Entry(0, "pkg", "Agenda", "pessoal")
    private val work = Entry(12, "pkg", "Agenda", "trabalho")
    private val bar = Entry(12, BAR, "IslandBar", "barra")

    @Test fun samePackageOnlyOpensInOtherProfile() {
        val rows = catalog(0, listOf(personal, work, work), " aGeN ")
        assertEquals(listOf(work), rows)
    }
    @Test fun noFallbackToPersonal() {
        assertTrue(catalog(0, listOf(personal), "").isEmpty())
    }
    @Test fun keepProfilesSeparateAndBarFirst() {
        val other = work.copy(profile = 13)
        assertEquals(listOf(bar, work, other), catalog(0, listOf(work, other, bar), ""))
    }
    @Test fun distinguishUnavailableStates() {
        assertTrue(status(1, true, true, false).contains("pausado"))
        assertTrue(status(1, false, true, false).contains("Desbloqueie"))
        assertTrue(status(1, false, false, true).contains("limitou"))
        assertTrue(status(0, false, false, false).contains("Nenhum"))
    }
}
