package com.segepi.entregafacil.facial

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "face_biometria", primaryKeys = ["funcionario_matricula"])
data class FaceBiometriaEntity(
    @ColumnInfo(name = "funcionario_matricula") val matricula: Long,
    @ColumnInfo(name = "str_facial") val strFacial: String
)
