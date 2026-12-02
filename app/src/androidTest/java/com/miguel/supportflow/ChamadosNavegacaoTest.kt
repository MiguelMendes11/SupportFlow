package com.miguel.supportflow

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import org.junit.Assert.assertEquals
import org.junit.Test

class ChamadosNavegacaoTest {
    @Test
    fun restauraPilhaComIdEFormulario() {
        val serializador = NavBackStackSerializer<NavKey>()
        val rotas = listOf(
            listOf(ChamadosNavKey.Lista, ChamadosNavKey.Detalhe(42)),
            listOf(ChamadosNavKey.Lista, ChamadosNavKey.Formulario)
        )
        for (esperado in rotas) {
            val pilha = NavBackStack<NavKey>(*esperado.toTypedArray())
            val salvo = encodeToSavedState(serializador, pilha, configuracaoDaPilha)
            val restaurado = decodeFromSavedState(serializador, salvo, configuracaoDaPilha)
            assertEquals(esperado, restaurado.toList())
        }
    }
}
