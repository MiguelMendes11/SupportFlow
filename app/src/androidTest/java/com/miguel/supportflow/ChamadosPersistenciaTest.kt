package com.miguel.supportflow

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.miguel.supportflow.data.ChamadoRepositoryImpl
import com.miguel.supportflow.data.SupportFlowDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ChamadosPersistenciaTest {
    @Test
    fun preservaDescricaoOpcionalAoReabrirEExcluir() = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val arquivo = "supportflow-teste-${UUID.randomUUID()}.db"
        suspend fun comBanco(teste: suspend (ChamadoRepository) -> Unit) {
            val banco = Room.databaseBuilder(contexto, SupportFlowDatabase::class.java, arquivo).build()
            try {
                teste(ChamadoRepositoryImpl(banco.chamadoDao()))
            } finally {
                banco.close()
            }
        }
        val chamado = Chamado(
            titulo = "Impressora",
            cliente = "Cliente de teste",
            prioridade = Prioridade.MEDIA,
            status = Status.PENDENTE
        )
        try {
            comBanco { repo ->
                assertTrue(withTimeout(10_000) { repo.observeChamados().first() }.isEmpty())
                repo.salvar(chamado)
            }
            comBanco { repo ->
                val salvo = withTimeout(10_000) { repo.observeChamados().first() }.single()
                assertTrue(salvo.id > 0)
                assertNull(salvo.descricao)
                assertEquals(chamado, salvo.copy(id = 0))
                repo.excluir(salvo)
                assertTrue(withTimeout(10_000) { repo.observeChamados().first() }.isEmpty())
            }
        } finally {
            contexto.deleteDatabase(arquivo)
        }
        Unit
    }
}
