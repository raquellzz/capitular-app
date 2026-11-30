package br.imd.ufrn.data.remoto.auth

import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.data.remoto.ProvedorDeToken
import br.imd.ufrn.data.remoto.criarClienteHttp
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.auth.ArmazenamentoDeSessao
import br.imd.ufrn.domain.auth.DadosLocaisDaConta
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
import kotlin.test.assertNotNull

class AuthRepositoryRemotoTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun loginCorretoSalvaSessao() =
        runTest {
            val armazenamento = ArmazenamentoFake()
            val repositorio =
                repositorio(armazenamento) { respond(sessaoJson, HttpStatusCode.OK, jsonHeaders) }

            val sessao = repositorio.login("pablo", "senha-correta")

            assertEquals("Pablo", sessao.user.displayName)
            assertEquals(sessao, armazenamento.sessao)
            assertEquals("access-token", armazenamento.sessao?.tokens?.accessToken)
        }

    @Test
    fun senhaErradaViraFalhaNaoAutenticado() =
        runTest {
            val repositorio =
                repositorio(ArmazenamentoFake()) {
                    respond("""{"detail":"Usuário ou senha inválidos"}""", HttpStatusCode.Unauthorized, jsonHeaders)
                }

            assertFailsWith<FalhaNoRepositorio.NaoAutenticado> {
                repositorio.login("pablo", "senha-errada")
            }
        }

    @Test
    fun semConexaoViraFalhaSemConexao() =
        runTest {
            val repositorio = repositorio(ArmazenamentoFake()) { throw IOException("sem rede") }

            assertFailsWith<FalhaNoRepositorio.SemConexao> {
                repositorio.login("pablo", "senha")
            }
        }

    @Test
    fun restauraSessaoSalva() =
        runTest {
            val armazenamento = ArmazenamentoFake()
            val repositorio =
                repositorio(armazenamento) { respond(sessaoJson, HttpStatusCode.OK, jsonHeaders) }
            val salva = repositorio.login("pablo", "senha")

            val restaurada = repositorio.restaurarSessao()

            assertNotNull(restaurada)
            assertEquals(salva, restaurada)
        }

    @Test
    fun logoutApagaASessaoEAsCopiasLocaisDaConta() =
        runTest {
            val armazenamento = ArmazenamentoFake()
            var apagou = 0
            val repositorio =
                repositorio(armazenamento, dadosLocais = listOf(DadosLocaisDaConta { apagou++ }, DadosLocaisDaConta { apagou++ })) {
                    respond(sessaoJson, HttpStatusCode.OK, jsonHeaders)
                }
            repositorio.login("pablo", "senha")

            repositorio.logout()

            assertEquals(null, armazenamento.sessao)
            assertEquals(2, apagou)
        }

    private fun repositorio(
        armazenamento: ArmazenamentoFake,
        dadosLocais: List<DadosLocaisDaConta> = emptyList(),
        handler: MockRequestHandler,
    ): AuthRepositoryRemoto {
        val cliente =
            criarClienteHttp(
                engine = MockEngine { requisicao -> handler(requisicao) },
                baseUrl = "http://servidor:8000",
                provedorDeToken = ProvedorDeToken { armazenamento.sessao?.tokens?.accessToken },
            )
        return AuthRepositoryRemoto(cliente, armazenamento, dadosLocais)
    }

    private class ArmazenamentoFake : ArmazenamentoDeSessao {
        var sessao: AuthSession? = null

        override suspend fun restaurar(): AuthSession? = sessao

        override suspend fun salvar(sessao: AuthSession) {
            this.sessao = sessao
        }

        override suspend fun limpar() {
            sessao = null
        }
    }

    private companion object {
        val sessaoJson =
            """
            {
              "user": {
                "id": "u1",
                "username": "pablo",
                "display_name": "Pablo",
                "timezone": "America/Fortaleza",
                "created_at": "2026-11-30T10:00:00Z"
              },
              "tokens": {
                "access_token": "access-token",
                "refresh_token": "refresh-token-12345678901234567890123456789012",
                "token_type": "bearer",
                "access_token_expires_at": "2026-11-30T11:00:00Z"
              }
            }
            """.trimIndent()
    }
}
