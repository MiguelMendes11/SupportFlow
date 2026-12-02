package com.miguel.supportflow

import android.app.Application
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miguel.supportflow.data.ChamadoRepositoryImpl
import com.miguel.supportflow.data.SupportFlowDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EstadoGravacao { EM_ANDAMENTO, SUCESSO, ERRO }

enum class OperacaoChamado { CADASTRAR, EXCLUIR }

data class Gravacao(
    val origem: String,
    val estado: EstadoGravacao,
    val operacao: OperacaoChamado
)

class ChamadosViewModel(
    application: Application,
    private val repository: ChamadoRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application, ChamadoRepositoryImpl(SupportFlowDatabase.getInstance(application).chamadoDao())
    )

    private val gravacaoInterna = MutableStateFlow<Gravacao?>(null)
    val gravacao = gravacaoInterna.asStateFlow()

    private val tentativa = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ChamadosUiState> = tentativa
        .flatMapLatest {
            flow { emitAll(repository.observeChamados()) }
                .map { chamados ->
                    if (chamados.isEmpty()) {
                        ChamadosUiState.Empty
                    } else {
                        ChamadosUiState.Content(chamados)
                    }
                }
                .onStart { emit(ChamadosUiState.Loading) }
                .catch {
                    Log.w(TAG, "Falha ao carregar chamados")
                    emit(ChamadosUiState.Error)
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChamadosUiState.Loading
        )

    fun recarregar() {
        tentativa.value++
    }

    fun salvar(origem: String, chamado: Chamado) =
        gravar(origem, OperacaoChamado.CADASTRAR) { repository.salvar(chamado) }

    fun excluir(origem: String, chamado: Chamado) =
        gravar(origem, OperacaoChamado.EXCLUIR) { repository.excluir(chamado) }

    fun consumirGravacao(resultado: Gravacao): Boolean =
        resultado.estado != EstadoGravacao.EM_ANDAMENTO &&
            gravacaoInterna.compareAndSet(resultado, null)

    private fun gravar(origem: String, tipo: OperacaoChamado, operacao: suspend () -> Unit) {
        val progresso = Gravacao(origem, EstadoGravacao.EM_ANDAMENTO, tipo)
        if (!gravacaoInterna.compareAndSet(null, progresso)) return

        viewModelScope.launch {
            try {
                operacao()
                gravacaoInterna.value = progresso.copy(estado = EstadoGravacao.SUCESSO)
            } catch (cancelamento: CancellationException) {
                gravacaoInterna.value = null
                throw cancelamento
            } catch (_: Exception) {
                Log.w(TAG, "Falha na operacao de chamado: ${tipo.name}")
                gravacaoInterna.value = progresso.copy(estado = EstadoGravacao.ERRO)
            }
        }
    }

    private companion object {
        const val TAG = "ChamadosViewModel"
    }
}
