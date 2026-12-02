package com.miguel.supportflow.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.miguel.supportflow.Chamado
import kotlinx.coroutines.flow.Flow

@Dao
interface ChamadoDao {

    @Query("SELECT * FROM chamados ORDER BY id DESC")
    fun observeChamados(): Flow<List<Chamado>>

    @Insert
    suspend fun inserir(chamado: Chamado)

    @Delete
    suspend fun excluir(chamado: Chamado)
}
