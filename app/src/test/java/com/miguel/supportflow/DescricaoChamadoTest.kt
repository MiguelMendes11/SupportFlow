package com.miguel.supportflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DescricaoChamadoTest {
    @Test
    fun trataTextoEmBrancoComoAusente() {
        assertNull(normalizarDescricao(""))
        assertNull(normalizarDescricao(" \t\n "))
    }

    @Test
    fun removeApenasEspacosExternos() {
        assertEquals("Falha na impressora", normalizarDescricao("  Falha na impressora\n"))
    }
}
