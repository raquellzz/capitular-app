package br.imd.ufrn.data.remoto.ranking

import br.imd.ufrn.data.local.CacheDeRanking
import br.imd.ufrn.data.remoto.ProvedorDeToken
import br.imd.ufrn.data.remoto.criarClienteHttp
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.ranking.Ranking
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RankingRepositoryRemotoTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun converteRankingESalvaNoCache() =
        runTest {
            val cache = CacheFake()
            val repositorio = repositorio(cache) { respond(rankingJson, HttpStatusCode.OK, jsonHeaders) }

            val resultado = repositorio.carregar("g1")

            assertEquals(1, resultado.itens.single().posicao)
            assertEquals("Pablo", resultado.itens.single().nome)
            assertEquals(120, resultado.itens.single().paginasLidas)
            assertEquals(resultado.itens, cache.itens?.toList())
            assertTrue(!resultado.desatualizado)
        }

    @Test
    fun semConexaoUsaCacheDesatualizado() =
        runTest {
            val salvo = Ranking(1, "Pablo", "pablo", 120, 3, 2)
            val cache = CacheFake(mutableListOf(salvo))
            val repositorio = repositorio(cache) { throw IOException("sem rede") }

            val resultado = repositorio.carregar("g1")

            assertEquals(listOf(salvo), resultado.itens)
            assertTrue(resultado.desatualizado)
        }

    @Test
    fun rankingComErro500ViraRespostaInvalida() =
        runTest {
            val repositorio =
                repositorio(CacheFake()) {
                    respond("""{"detail":"erro"}""", HttpStatusCode.InternalServerError, jsonHeaders)
                }

            val falha =
                assertFailsWith<FalhaNoRepositorio.RespostaInvalida> {
                    repositorio.carregar("g1")
                }
            assertEquals(500, falha.status)
        }

    private fun repositorio(
        cache: CacheFake,
        handler: MockRequestHandler,
    ): RankingRepositoryRemoto {
        val cliente =
            criarClienteHttp(
                engine = MockEngine { requisicao -> handler(requisicao) },
                baseUrl = "http://servidor:8000",
                provedorDeToken = ProvedorDeToken { "token" },
            )
        return RankingRepositoryRemoto(cliente, cache)
    }

    private class CacheFake(
        var itens: MutableList<Ranking>? = null,
    ) : CacheDeRanking {
        override suspend fun buscar(grupoId: String): List<Ranking>? = itens

        override suspend fun salvar(
            grupoId: String,
            itens: List<Ranking>,
        ) {
            this.itens = itens.toMutableList()
        }
    }

    private companion object {
        val rankingJson =
            """
            {
              "group_id": "g1",
              "week_start": "2026-11-30",
              "week_end": "2026-12-07",
              "entries": [
                {
                  "position": 1,
                  "user": {
                    "id": "u1",
                    "username": "pablo",
                    "display_name": "Pablo",
                    "timezone": "America/Fortaleza",
                    "created_at": "2026-11-30T10:00:00Z"
                  },
                  "pages_read": 120,
                  "checkins": 3,
                  "current_streak": 2
                }
              ]
            }
            """.trimIndent()
    }
}
