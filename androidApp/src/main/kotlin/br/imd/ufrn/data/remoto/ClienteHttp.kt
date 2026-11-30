package br.imd.ufrn.data.remoto

import br.imd.ufrn.data.remoto.auth.RefreshTokenRequest
import br.imd.ufrn.data.remoto.auth.TokensDto
import br.imd.ufrn.data.remoto.auth.paraDominio
import br.imd.ufrn.domain.auth.TokenPair
import io.ktor.client.HttpClient
import io.ktor.client.call.HttpClientCall
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/** Fornece o token de acesso da sessão atual, ou `null` se ninguém entrou. */
fun interface ProvedorDeToken {
    fun tokenDeAcesso(): String?
}

/**
 * Sessão cujo token de acesso pode ser renovado. O token de acesso do backend
 * vale 15 minutos; com ele vencido, o cliente pede outro em `auth/refresh`
 * usando o token de renovação, que vale dias.
 */
interface SessaoRenovavel : ProvedorDeToken {
    fun tokenDeRenovacao(): String?

    /** Guarda os tokens novos devolvidos pelo servidor. */
    suspend fun renovada(tokens: TokenPair)

    /** O servidor recusou a renovação: a sessão acabou e é preciso entrar de novo. */
    suspend fun expirou()
}

/** JSON da API: campos novos no backend não quebram o app. */
val JsonDaApi =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

/**
 * Cliente HTTP compartilhado por todos os repositórios remotos.
 *
 * - `expectSuccess = true`: respostas 4xx e 5xx viram exceção (traduzidas por `chamadaDeRede`).
 * - Base `.../api/v1/`: nos repositórios, use caminhos **sem barra inicial**, ex.: `get("groups/$id/feed")`.
 * - Em POST/PUT com JSON, declare `contentType(ContentType.Application.Json)` na requisição.
 * - O token é lido a cada requisição, então trocar de sessão não exige recriar o cliente.
 * - Se [provedorDeToken] for uma [SessaoRenovavel], um 401 renova o token e repete a requisição.
 */
fun criarClienteHttp(
    engine: HttpClientEngine,
    baseUrl: String,
    provedorDeToken: ProvedorDeToken,
): HttpClient {
    val raiz = baseUrl.trimEnd('/') + "/api/v1/"
    val cliente =
        HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(JsonDaApi)
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 20_000
            }
            defaultRequest {
                url(raiz)
                provedorDeToken.tokenDeAcesso()?.let { token ->
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            }
        }
    if (provedorDeToken is SessaoRenovavel) {
        RenovacaoDeToken(provedorDeToken, raiz).instalarEm(cliente)
    }
    return cliente
}

/**
 * Renova o token de acesso quando o servidor responde 401.
 *
 * O backend invalida o token de renovação a cada uso, então só UMA renovação pode
 * acontecer por vez: as requisições que recebem 401 juntas esperam no [mutex] e,
 * se outra já renovou, apenas repetem com o token novo.
 */
private class RenovacaoDeToken(
    private val sessao: SessaoRenovavel,
    private val raiz: String,
) {
    private val mutex = Mutex()

    fun instalarEm(cliente: HttpClient) {
        cliente.plugin(HttpSend).intercept { pedido ->
            val tokenUsado = pedido.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
            val recusa =
                try {
                    val chamada = execute(pedido)
                    if (chamada.response.status != HttpStatusCode.Unauthorized || !podeRenovar(pedido, tokenUsado)) {
                        return@intercept chamada
                    }
                    null
                } catch (erro: ClientRequestException) {
                    if (erro.response.status != HttpStatusCode.Unauthorized || !podeRenovar(pedido, tokenUsado)) throw erro
                    erro
                }

            val novoToken = renovar(tokenUsado) { refresh -> execute(refresh) }
            if (novoToken == null) {
                // Sem renovação: devolve o 401 original, que vira FalhaNoRepositorio.NaoAutenticado.
                if (recusa != null) throw recusa
                return@intercept execute(pedido)
            }
            pedido.headers[HttpHeaders.Authorization] = "Bearer $novoToken"
            execute(pedido)
        }
    }

    /** Não renova os próprios pedidos de login, cadastro e renovação, nem pedidos sem token. */
    private fun podeRenovar(
        pedido: HttpRequestBuilder,
        tokenUsado: String?,
    ) = tokenUsado != null && !pedido.url.buildString().contains("/api/v1/auth/")

    /** Devolve o token para repetir o pedido, ou `null` se a sessão acabou. */
    private suspend fun renovar(
        tokenUsado: String?,
        enviar: suspend (HttpRequestBuilder) -> HttpClientCall,
    ): String? =
        mutex.withLock {
            // Outra requisição já renovou enquanto esta esperava.
            sessao.tokenDeAcesso()?.takeIf { it != tokenUsado }?.let { return@withLock it }
            val renovacao = sessao.tokenDeRenovacao() ?: return@withLock null

            val pedido =
                HttpRequestBuilder().apply {
                    method = HttpMethod.Post
                    url.takeFrom(raiz + "auth/refresh")
                    // Montado à mão: este envio não passa pelo ContentNegotiation.
                    setBody(TextContent(JsonDaApi.encodeToString(RefreshTokenRequest.serializer(), RefreshTokenRequest(renovacao)), ContentType.Application.Json))
                }
            val resposta =
                try {
                    enviar(pedido)
                } catch (erro: ClientRequestException) {
                    erro.response.call
                }
            when {
                resposta.response.status == HttpStatusCode.OK -> {
                    val tokens = resposta.body<TokensDto>().paraDominio()
                    sessao.renovada(tokens)
                    tokens.accessToken
                }
                resposta.response.status == HttpStatusCode.Unauthorized -> {
                    sessao.expirou()
                    null
                }
                // Outro erro do servidor: mantém a sessão e deixa o 401 original seguir.
                else -> null
            }
        }
}
