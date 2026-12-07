package com.segepi.entregafacil.facial

import android.content.Context

class FacialServiceImpl(context: Context) : FacialService {

    private val dao = FaceDatabase.get(context).dao()

    override suspend fun temFacial(matricula: Long): Boolean = dao.get(matricula) != null

    override suspend fun getFacial(matricula: Long): String? = dao.get(matricula)?.strFacial

    override suspend fun salvarFacial(matricula: Long, strFacial: String) {
        dao.insert(FaceBiometriaEntity(matricula = matricula, strFacial = strFacial))
    }
}
