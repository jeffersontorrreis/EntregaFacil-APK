package com.segepi.entregafacil.facial

interface FacialService {
    suspend fun temFacial(matricula: Long): Boolean
    suspend fun getFacial(matricula: Long): String?
    suspend fun salvarFacial(matricula: Long, strFacial: String)
}
