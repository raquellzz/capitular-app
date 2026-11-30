package br.imd.ufrn.data.remoto.ranking

import br.imd.ufrn.data.local.CacheDeRanking
import br.imd.ufrn.data.remoto.chamadaDeRede
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.ranking.Ranking
import br.imd.ufrn.domain.ranking.RankingRepository
import br.imd.ufrn.domain.ranking.ResultadoDoRanking
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class RankingUsuarioDto(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
private data class RankingEntradaDto(
    val position: Int,
    val user: RankingUsuarioDto,
    @SerialName("pages_read") val pagesRead: Int,
    val checkins: Int,
    @SerialName("current_streak") val currentStreak: Int,
)

@Serializable
private data class RankingSemanalDto(
    val entries: List<RankingEntradaDto>,
)

class RankingRepositoryRemoto(
    private val cliente: HttpClient,
    private val cache: CacheDeRanking,
) : RankingRepository {
    override suspend fun carregar(grupoId: String): ResultadoDoRanking =
        try {
            val itens =
                chamadaDeRede {
                    cliente
                        .get("groups/$grupoId/ranking")
                        .body<RankingSemanalDto>()
                        .entries
                        .map { it.paraDominio() }
                }
            cache.salvar(grupoId, itens)
            ResultadoDoRanking(itens)
        } catch (falha: FalhaNoRepositorio.SemConexao) {
            cache.buscar(grupoId)?.let { ResultadoDoRanking(it, desatualizado = true) } ?: throw falha
        }
}

private fun RankingEntradaDto.paraDominio() =
    Ranking(
        posicao = position,
        nome = user.displayName,
        usuario = user.username,
        paginasLidas = pagesRead,
        checkIns = checkins,
        sequenciaAtual = currentStreak,
    )
