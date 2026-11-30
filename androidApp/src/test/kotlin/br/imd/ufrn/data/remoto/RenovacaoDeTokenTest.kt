package br.imd.ufrn.data.remoto

import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.auth.TokenPair
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RenovacaoDeTokenTest {
    @Serializable
    private data class ItemDto(
        val id: String,
    )

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private class SessaoFalsa(
        var acesso: String? = "velho",
        var renovacao: String? = "renovacao-1",
    ) : SessaoRenovavel {
        var expirou = false

        override fun tokenDeAcesso() = acesso

        override fun tokenDeRenovacao() = renovacao

        override suspend fun renovada(tokens: TokenPair) {
            acesso = tokens.accessToken
            renovacao = tokens.refreshToken
        }

        override suspend fun expirou() {
            expirou = true
            acesso = null
            renovacao = null
        }
    }

    private val renovacoes = mutableListOf<HttpRequestData>()

    private fun MockRequestHandleScope.tokensNovos(): HttpResponseData =
        respond(
            """{"access_token":"novo","refresh_token":"renovacao-2","token_type":"bearer","access_token_expires_at":"2026-11-30T12:00:00Z"}""",
            HttpStatusCode.OK,
            jsonHeaders,
        )

    /** API falsa: aceita só o token "novo" e responde a renovação com [aoRenovar]. */
    private fun cliente(
        sessao: SessaoFalsa,
        aoRenovar: MockRequestHandleScope.() -> HttpResponseData = { tokensNovos() },
    ) = criarClienteHttp(
        engine =
            MockEngine { pedido ->
                when {
                    pedido.url.encodedPath.endsWith("/auth/refresh") -> {
                        renovacoes += pedido
                        aoRenovar()
                    }
                    pedido.url.encodedPath.endsWith("/auth/login") ->
                        respond("""{"detail":"Usuário ou senha inválidos"}""", HttpStatusCode.Unauthorized, jsonHeaders)
                    pedido.headers[HttpHeaders.Authorization] == "Bearer novo" ->
                        respond("""{"id":"1"}""", HttpStatusCode.OK, jsonHeaders)
                    else -> respond("""{"detail":"token expirado"}""", HttpStatusCode.Unauthorized, jsonHeaders)
                }
            },
        baseUrl = "http://servidor:8000",
        provedorDeToken = sessao,
    )

    @Test
    fun tokenVencidoERenovadoEAPedidoERepetido() =
        runTest {
            val sessao = SessaoFalsa()

            val item = chamadaDeRede { cliente(sessao).get("itens/1").body<ItemDto>() }

            assertEquals(ItemDto("1"), item)
            assertEquals("novo", sessao.acesso)
            assertEquals("renovacao-2", sessao.renovacao)
            assertEquals("""{"refresh_token":"renovacao-1"}""", String(renovacoes.single().body.toByteArray()))
        }

    @Test
    fun variosPedidosAoMesmoTempoRenovamUmaVezSo() =
        runTest {
            val sessao = SessaoFalsa()
            val cliente = cliente(sessao)

            val itens = List(3) { async { cliente.get("itens/$it").body<ItemDto>() } }.awaitAll()

            assertEquals(3, itens.size)
            assertEquals(1, renovacoes.size, "o refresh token só pode ser usado uma vez")
        }

    @Test
    fun renovacaoRecusadaEncerraASessao() =
        runTest {
            val sessao = SessaoFalsa()
            val cliente = cliente(sessao) { respond("""{"detail":"expirado"}""", HttpStatusCode.Unauthorized, jsonHeaders) }

            assertFailsWith<FalhaNoRepositorio.NaoAutenticado> { chamadaDeRede { cliente.get("itens/1").body<ItemDto>() } }

            assertTrue(sessao.expirou)
            assertNull(sessao.acesso)
        }

    @Test
    fun semRedeNaRenovacaoNaoEncerraASessao() =
        runTest {
            val sessao = SessaoFalsa()
            val cliente = cliente(sessao) { throw IOException("sem rede") }

            assertFailsWith<FalhaNoRepositorio.SemConexao> { chamadaDeRede { cliente.get("itens/1").body<ItemDto>() } }

            assertEquals(false, sessao.expirou)
            assertEquals("velho", sessao.acesso)
        }

    @Test
    fun loginComSenhaErradaNaoTentaRenovar() =
        runTest {
            val sessao = SessaoFalsa()

            assertFailsWith<FalhaNoRepositorio.NaoAutenticado> { chamadaDeRede { cliente(sessao).post("auth/login") } }

            assertTrue(renovacoes.isEmpty())
        }
}

private fun io.ktor.http.content.OutgoingContent.toByteArray(): ByteArray =
    (this as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes()
