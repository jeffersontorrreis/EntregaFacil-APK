package com.segepi.entregafacil.facial

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FaceBiometriaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FaceBiometriaEntity)

    @Query("SELECT * FROM face_biometria WHERE funcionario_matricula = :matricula")
    suspend fun get(matricula: Long): FaceBiometriaEntity?

    @Query("DELETE FROM face_biometria WHERE funcionario_matricula = :matricula")
    suspend fun delete(matricula: Long)
}
