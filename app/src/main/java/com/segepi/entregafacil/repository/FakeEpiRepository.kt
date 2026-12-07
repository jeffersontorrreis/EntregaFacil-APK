package com.segepi.entregafacil.repository

import com.segepi.entregafacil.model.EpiCatalogo
import com.segepi.entregafacil.model.SolicitacaoEpi
import com.segepi.entregafacil.model.StatusSolicitacao
import com.segepi.entregafacil.model.Usuario
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date

object FakeEpiRepository : EpiRepository {

    private fun daysAgo(days: Int): Date {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return cal.time
    }

    private fun daysFromNow(days: Int): Date {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.time
    }

    private val usuarios = listOf(
        Usuario(1, "joao.silva",      "1234", "João Silva",      "Operador de Produção",    "Manutenção",  false),
        Usuario(2, "maria.santos",    "1234", "Maria Santos",    "Técnica de Segurança",    "Produção",    false),
        Usuario(3, "carlos.oliveira", "1234", "Carlos Oliveira", "Mecânico",                "Manutenção",  false),
        Usuario(4, "ana.ferreira",    "1234", "Ana Ferreira",    "Técnica de Seg. Trabalho","SESMT",       true),
        Usuario(5, "pedro.costa",     "1234", "Pedro Costa",     "Técnico de Seg. Trabalho","SESMT",       true)
    )

    private val catalogo = listOf(
        EpiCatalogo(1, "Capacete de Segurança",   "Protege contra impactos e quedas de objetos",          true),
        EpiCatalogo(2, "Luva de Proteção",         "Protege as mãos contra cortes e abrasões",             true),
        EpiCatalogo(3, "Bota de Segurança",        "Protege os pés contra impactos e perfurações",         true),
        EpiCatalogo(4, "Óculos de Proteção",       "Protege os olhos contra partículas e respingos",       true),
        EpiCatalogo(5, "Protetor Auricular",       "Reduz a exposição a ruídos acima do limite seguro",    true),
        EpiCatalogo(6, "Colete Refletivo",         "Aumenta a visibilidade em áreas de risco",             false)
    )

    private val solicitacoes = mutableListOf(
        // João pode solicitar Capacete (entregue há 100 dias > 90 dias)
        SolicitacaoEpi(1, usuarios[0], catalogo[0], StatusSolicitacao.Entregue,  daysAgo(120), daysAgo(100)),
        // João NÃO pode solicitar Luva (entregue há 30 dias < 90 dias)
        SolicitacaoEpi(2, usuarios[0], catalogo[1], StatusSolicitacao.Entregue,  daysAgo(35),  daysAgo(30)),
        // Maria tem solicitação de Bota em análise (operador precisa aprovar)
        SolicitacaoEpi(3, usuarios[1], catalogo[2], StatusSolicitacao.EmAnalise, daysAgo(2),   null),
        // Carlos teve solicitação de Óculos recusada
        SolicitacaoEpi(4, usuarios[2], catalogo[3], StatusSolicitacao.Recusado,  daysAgo(10),  null, "Estoque insuficiente no momento"),
        // Maria tem Protetor Auricular agendado para daqui 3 dias
        SolicitacaoEpi(5, usuarios[1], catalogo[4], StatusSolicitacao.AguardandoEntrega,  daysAgo(5),   daysFromNow(3))
    )

    private var nextId = 6L

    override suspend fun login(login: String, senha: String): Usuario? {
        delay(500)
        return usuarios.firstOrNull { it.login == login.trim() && it.senha == senha }
    }

    override suspend fun getCatalogo(): List<EpiCatalogo> {
        delay(400)
        return catalogo
    }

    override suspend fun podeSolicitarEpi(usuarioId: Long, epiId: Long): Boolean {
        delay(300)
        val userSols = solicitacoes.filter { it.usuario.id == usuarioId && it.epi.id == epiId }

        // Bloqueia se já houver solicitação ativa para o mesmo EPI
        if (userSols.any { it.status == StatusSolicitacao.EmAnalise || it.status == StatusSolicitacao.AguardandoEntrega }) {
            return false
        }

        // Bloqueia se a última entrega tiver menos de 90 dias
        val ultimaEntrega = userSols
            .filter { it.status == StatusSolicitacao.Entregue }
            .maxByOrNull { it.dataAgendada?.time ?: 0L }

        if (ultimaEntrega != null) {
            val diasDesdeEntrega = (Date().time - (ultimaEntrega.dataAgendada?.time ?: 0L)) / (1000L * 60 * 60 * 24)
            if (diasDesdeEntrega < 90) return false
        }

        return true
    }

    override suspend fun getSolicitacaoAtiva(usuarioId: Long, epiId: Long): SolicitacaoEpi? {
        delay(200)
        return solicitacoes.firstOrNull {
            it.usuario.id == usuarioId && it.epi.id == epiId &&
                (it.status == StatusSolicitacao.EmAnalise || it.status == StatusSolicitacao.AguardandoEntrega)
        }
    }

    override suspend fun cancelarSolicitacao(id: Long) {
        delay(400)
        solicitacoes.removeIf { it.id == id }
    }

    override suspend fun criarSolicitacao(usuarioId: Long, epiId: Long): SolicitacaoEpi {
        delay(600)
        val usuario = usuarios.firstOrNull { it.id == usuarioId }
            ?: throw Exception("Usuário não encontrado")
        val epi = catalogo.firstOrNull { it.id == epiId }
            ?: throw Exception("EPI não encontrado")
        if (!podeSolicitarEpi(usuarioId, epiId))
            throw Exception("Solicitação não permitida")

        val nova = SolicitacaoEpi(
            id = nextId++,
            usuario = usuario,
            epi = epi,
            status = StatusSolicitacao.EmAnalise,
            dataSolicitacao = Date()
        )
        solicitacoes.add(nova)
        return nova
    }

    override suspend fun getMinhasSolicitacoes(usuarioId: Long): List<SolicitacaoEpi> {
        delay(400)
        return solicitacoes
            .filter { it.usuario.id == usuarioId }
            .sortedByDescending { it.dataSolicitacao }
    }

    override suspend fun getSolicitacoesPendentes(): List<SolicitacaoEpi> {
        delay(400)
        return solicitacoes
            .filter { it.status == StatusSolicitacao.EmAnalise || it.status == StatusSolicitacao.AguardandoEntrega }
            .sortedByDescending { it.dataSolicitacao }
    }

    override suspend fun getSolicitacao(id: Long): SolicitacaoEpi? {
        delay(300)
        return solicitacoes.firstOrNull { it.id == id }
    }

    override suspend fun aprovarSolicitacao(id: Long, dataAgendada: Date): SolicitacaoEpi {
        delay(500)
        val idx = solicitacoes.indexOfFirst { it.id == id }
        if (idx < 0) throw Exception("Solicitação não encontrada")
        val atualizada = solicitacoes[idx].copy(status = StatusSolicitacao.AguardandoEntrega, dataAgendada = dataAgendada)
        solicitacoes[idx] = atualizada
        return atualizada
    }

    override suspend fun recusarSolicitacao(id: Long, motivo: String): SolicitacaoEpi {
        delay(500)
        val idx = solicitacoes.indexOfFirst { it.id == id }
        if (idx < 0) throw Exception("Solicitação não encontrada")
        val atualizada = solicitacoes[idx].copy(status = StatusSolicitacao.Recusado, motivoRecusa = motivo)
        solicitacoes[idx] = atualizada
        return atualizada
    }

    override suspend fun confirmarEntrega(id: Long): SolicitacaoEpi {
        delay(500)
        val idx = solicitacoes.indexOfFirst { it.id == id }
        if (idx < 0) throw Exception("Solicitação não encontrada")
        val atualizada = solicitacoes[idx].copy(status = StatusSolicitacao.Entregue, dataAgendada = Date())
        solicitacoes[idx] = atualizada
        return atualizada
    }

    override suspend fun reagendarEntrega(id: Long, novaData: Date): SolicitacaoEpi {
        delay(500)
        val idx = solicitacoes.indexOfFirst { it.id == id }
        if (idx < 0) throw Exception("Solicitação não encontrada")
        val atualizada = solicitacoes[idx].copy(dataAgendada = novaData)
        solicitacoes[idx] = atualizada
        return atualizada
    }
}
