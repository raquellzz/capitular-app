package br.imd.ufrn.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.imd.ufrn.data.remoto.JsonDaApi
import br.imd.ufrn.domain.auth.DadosLocaisDaConta
import br.imd.ufrn.domain.ranking.Ranking
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

interface CacheDeRanking {
    suspend fun buscar(grupoId: String): List<Ranking>?

    suspend fun salvar(
        grupoId: String,
        itens: List<Ranking>,
    )
}

@Serializable
private data class RankingCacheDto(
    val itens: List<RankingCacheItemDto>,
)

@Serializable
private data class RankingCacheItemDto(
    val posicao: Int,
    val nome: String,
    val usuario: String,
    val paginasLidas: Int,
    val checkIns: Int,
    val sequenciaAtual: Int,
    val avatarUrl: String? = null,
)

class CacheDeRankingDataStore(
    private val dataStore: DataStore<Preferences>,
) : CacheDeRanking,
    DadosLocaisDaConta {
    override suspend fun buscar(grupoId: String): List<Ranking>? =
        dataStore.data.first()[chave(grupoId)]?.let { dados ->
            runCatching {
                JsonDaApi.decodeFromString<RankingCacheDto>(dados).itens.map { it.paraDominio() }
            }.getOrNull()
        }

    override suspend fun salvar(
        grupoId: String,
        itens: List<Ranking>,
    ) {
        val dados = RankingCacheDto(itens.map { it.paraDto() })
        dataStore.edit { preferencias ->
            preferencias[chave(grupoId)] = JsonDaApi.encodeToString(dados)
        }
    }

    /** Apaga o ranking guardado de todos os grupos (chaves `ranking.*`). */
    override suspend fun apagar() {
        dataStore.edit { preferencias ->
            preferencias.asMap().keys
                .filter { it.name.startsWith(PREFIXO) }
                .forEach { preferencias.remove(it) }
        }
    }

    private fun chave(grupoId: String) = stringPreferencesKey(PREFIXO + grupoId)

    private companion object {
        const val PREFIXO = "ranking."
    }
}

private fun RankingCacheItemDto.paraDominio() =
    Ranking(
        posicao = posicao,
        nome = nome,
        usuario = usuario,
        paginasLidas = paginasLidas,
        checkIns = checkIns,
        sequenciaAtual = sequenciaAtual,
        avatarUrl = avatarUrl,
    )

private fun Ranking.paraDto() =
    RankingCacheItemDto(
        posicao = posicao,
        nome = nome,
        usuario = usuario,
        paginasLidas = paginasLidas,
        checkIns = checkIns,
        sequenciaAtual = sequenciaAtual,
        avatarUrl = avatarUrl,
    )
