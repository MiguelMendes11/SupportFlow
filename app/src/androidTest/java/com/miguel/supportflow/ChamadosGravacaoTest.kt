package com.miguel.supportflow

import android.app.Application
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class ChamadosGravacaoTest {
    @Test
    fun bloqueiaDuplicataEPermiteRepetirDepoisDaFalha() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as Application
        val repository = RepositorioControlado()
        val viewModel = ChamadosViewModel(application, repository)
        val chamado = Chamado(titulo = "Teste", cliente = "Cliente", prioridade = Prioridade.MEDIA,
            status = Status.PENDENTE)

        withContext(Dispatchers.Main) {
            viewModel.salvar("formulario", chamado)
            viewModel.salvar("formulario", chamado)
        }
        assertEquals(EstadoGravacao.EM_ANDAMENTO, viewModel.gravacao.value?.estado)
        assertEquals(1, repository.salvamentos)
        repository.liberarSalvamento.complete(Unit)
        val erro = withTimeout(5_000) {
            viewModel.gravacao.first { it?.estado == EstadoGravacao.ERRO }
        } ?: error("Resultado de erro ausente")
        assertTrue(viewModel.consumirGravacao(erro))

        withContext(Dispatchers.Main) {
            viewModel.salvar("formulario", chamado)
        }
        val sucesso = withTimeout(5_000) {
            viewModel.gravacao.first { it?.estado == EstadoGravacao.SUCESSO }
        } ?: error("Resultado de sucesso ausente")
        assertEquals(2, repository.salvamentos)
        assertFalse(viewModel.consumirGravacao(sucesso.copy(origem = "outra-tela")))
        assertEquals(EstadoGravacao.SUCESSO, viewModel.gravacao.value?.estado)
        assertTrue(viewModel.consumirGravacao(sucesso))
        assertFalse(viewModel.consumirGravacao(sucesso))
        assertNull(viewModel.gravacao.value)

        withContext(Dispatchers.Main) {
            viewModel.excluir("detalhe", chamado)
        }
        withTimeout(5_000) { viewModel.gravacao.first { it?.estado == EstadoGravacao.SUCESSO } }
        assertEquals(1, repository.exclusoes)
    }

    @Test
    fun representaLoadingErroVazioEConteudoAposRecarregar() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as Application
        val registros = MutableStateFlow(emptyList<Chamado>())
        val repository = object : ChamadoRepository {
            var primeiraLeitura = true
            override fun observeChamados(): Flow<List<Chamado>> {
                if (primeiraLeitura) {
                    primeiraLeitura = false
                    error("Falha de leitura simulada")
                }
                return registros
            }
            override suspend fun salvar(chamado: Chamado) = Unit
            override suspend fun excluir(chamado: Chamado) = Unit
        }
        val viewModel = ChamadosViewModel(application, repository)
        assertEquals(ChamadosUiState.Loading, viewModel.uiState.value)
        withTimeout(5_000) { viewModel.uiState.first { it == ChamadosUiState.Error } }
        withContext(Dispatchers.Main) { viewModel.recarregar() }
        withTimeout(5_000) { viewModel.uiState.first { it == ChamadosUiState.Empty } }

        val chamado = Chamado(titulo = "Teste", cliente = "Cliente", prioridade = Prioridade.MEDIA,
            status = Status.PENDENTE)
        registros.value = listOf(chamado)
        val estado = withTimeout(5_000) { viewModel.uiState.first { it is ChamadosUiState.Content } }
        assertEquals(ChamadosUiState.Content(listOf(chamado)), estado)
    }

    private class RepositorioControlado : ChamadoRepository {
        val liberarSalvamento = CompletableDeferred<Unit>()
        var salvamentos = 0
        var exclusoes = 0

        override fun observeChamados() = flowOf(emptyList<Chamado>())

        override suspend fun salvar(chamado: Chamado) {
            salvamentos++
            if (salvamentos == 1) {
                liberarSalvamento.await()
                error("Falha simulada")
            }
        }

        override suspend fun excluir(chamado: Chamado) {
            exclusoes++
        }
    }
}
