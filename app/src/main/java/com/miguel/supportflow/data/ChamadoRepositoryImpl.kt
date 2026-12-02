package com.miguel.supportflow.data

import com.miguel.supportflow.Chamado
import com.miguel.supportflow.ChamadoRepository
import kotlinx.coroutines.flow.Flow

class ChamadoRepositoryImpl(
    private val chamadoDao: ChamadoDao
) : ChamadoRepository {

    override fun observeChamados(): Flow<List<Chamado>> = chamadoDao.observeChamados()

    override suspend fun salvar(chamado: Chamado) {
        chamadoDao.inserir(chamado)
    }

    override suspend fun excluir(chamado: Chamado) {
        chamadoDao.excluir(chamado)
    }
}
