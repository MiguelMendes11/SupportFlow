package com.miguel.supportflow

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import java.util.UUID

@Serializable
sealed interface ChamadosNavKey : NavKey {

    @Serializable
    data object Lista : ChamadosNavKey

    @Serializable
    data object Formulario : ChamadosNavKey

    @Serializable
    data class Detalhe(val chamadoId: Int) : ChamadosNavKey
}

internal val configuracaoDaPilha = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(ChamadosNavKey.Lista.serializer())
            subclass(ChamadosNavKey.Formulario.serializer())
            subclass(ChamadosNavKey.Detalhe.serializer())
        }
    }
}

@Composable
fun ChamadosNavGraph() {
    val pilha = rememberNavBackStack(configuracaoDaPilha, ChamadosNavKey.Lista)
    val viewModel: ChamadosViewModel = viewModel()
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val gravacao by viewModel.gravacao.collectAsStateWithLifecycle()
    val ocupado = gravacao?.estado == EstadoGravacao.EM_ANDAMENTO
    val avisos = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()
    var origem by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }

    val origemAtual = origem

    fun voltar() {
        if (pilha.size > 1) {
            pilha.removeAt(pilha.lastIndex)
            origem = UUID.randomUUID().toString()
        }
    }

    fun abrir(destino: ChamadosNavKey) {
        if (pilha.lastOrNull() == ChamadosNavKey.Lista) {
            origem = UUID.randomUUID().toString()
            pilha.add(destino)
        }
    }

    val resultado = gravacao?.takeIf { it.estado != EstadoGravacao.EM_ANDAMENTO }
    val mensagem = resultado?.let {
        stringResource(
            when (it.operacao) {
                OperacaoChamado.CADASTRAR -> if (it.estado == EstadoGravacao.SUCESSO) {
                    R.string.chamado_salvo
                } else {
                    R.string.erro_salvar
                }
                OperacaoChamado.EXCLUIR -> if (it.estado == EstadoGravacao.SUCESSO) {
                    R.string.chamado_excluido
                } else {
                    R.string.erro_excluir
                }
            }
        )
    }
    LaunchedEffect(resultado) {
        if (resultado != null && mensagem != null && viewModel.consumirGravacao(resultado)) {
            if (resultado.origem == origem && resultado.estado == EstadoGravacao.SUCESSO) {
                voltar()
            }
            escopo.launch { avisos.showSnackbar(mensagem) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = pilha,
            onBack = ::voltar,
            entryProvider = entryProvider {
                entry<ChamadosNavKey.Lista> {
                    ListaChamadosScreen(
                        uiState = estado,
                        onChamadoClick = { abrir(ChamadosNavKey.Detalhe(it.id)) },
                        onNovoChamadoClick = { abrir(ChamadosNavKey.Formulario) },
                        onTentarNovamente = viewModel::recarregar
                    )
                }
                entry<ChamadosNavKey.Detalhe> { chave ->
                    DetalheChamadoScreen(
                        uiState = estado,
                        chamadoId = chave.chamadoId,
                        onVoltarClick = ::voltar,
                        onTentarNovamente = viewModel::recarregar,
                        onExcluirClick = {
                            if (origemAtual == origem && pilha.lastOrNull() == chave) {
                                viewModel.excluir(origemAtual, it)
                            }
                        },
                        exclusaoEmAndamento = ocupado
                    )
                }
                entry<ChamadosNavKey.Formulario> {
                    FormularioChamadoScreen(
                        onVoltarClick = ::voltar,
                        onSalvar = {
                            if (origemAtual == origem && pilha.lastOrNull() == ChamadosNavKey.Formulario) {
                                viewModel.salvar(origemAtual, it)
                            }
                        },
                        salvando = ocupado
                    )
                }
            }
        )
        if (ocupado) LinearProgressIndicator(Modifier.align(Alignment.TopCenter))
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter))
    }
}
