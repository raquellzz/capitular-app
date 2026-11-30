package br.imd.ufrn.domain.ranking

data class Ranking(
    val posicao: Int,
    val nome: String,
    val usuario: String,
    val paginasLidas: Int,
    val checkIns: Int,
    val sequenciaAtual: Int,
    val avatarUrl: String? = null,
)

data class ResultadoDoRanking(
    val itens: List<Ranking>,
    val desatualizado: Boolean = false,
)

interface RankingRepository {
    suspend fun carregar(grupoId: String): ResultadoDoRanking
}
