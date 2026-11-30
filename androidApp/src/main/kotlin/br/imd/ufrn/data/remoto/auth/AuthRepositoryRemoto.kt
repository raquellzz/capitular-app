package br.imd.ufrn.data.remoto.auth

import br.imd.ufrn.data.remoto.chamadaDeRede
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.auth.ArmazenamentoDeSessao
import br.imd.ufrn.domain.auth.AuthRepository
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.auth.DadosLocaisDaConta
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.Flow

class AuthRepositoryRemoto(
    private val cliente: HttpClient,
    private val armazenamento: ArmazenamentoDeSessao,
    /** Caches da conta (feed, grupos, ranking) apagados no logout. */
    private val dadosLocais: List<DadosLocaisDaConta> = emptyList(),
) : AuthRepository {
    override suspend fun login(
        identificador: String,
        senha: String,
    ): AuthSession =
        autenticar {
            cliente
                .post("auth/login") {
                    contentType(ContentType.Application.Json)
                    setBody(LoginRequest(identificador.trim(), senha))
                }.body<SessaoDto>()
                .paraDominio()
        }

    override suspend fun cadastrar(
        email: String,
        usuario: String,
        nome: String,
        senha: String,
    ): AuthSession =
        autenticar {
            cliente
                .post("auth/register") {
                    contentType(ContentType.Application.Json)
                    setBody(
                        RegisterRequest(
                            email = email.trim().lowercase(),
                            username = usuario.trim().lowercase(),
                            displayName = nome.trim(),
                            password = senha,
                        ),
                    )
                }.body<SessaoDto>()
                .paraDominio()
        }

    override suspend fun restaurarSessao(): AuthSession? = armazenamento.restaurar()

    override fun sessaoAtiva(): Flow<AuthSession?> = armazenamento.fluxoDaSessao

    override suspend fun logout() {
        val sessao = armazenamento.restaurar()
        armazenamento.limpar()
        dadosLocais.forEach { it.apagar() }
        val refreshToken = sessao?.tokens?.refreshToken ?: return
        try {
            chamadaDeRede {
                cliente.post("auth/logout") {
                    contentType(ContentType.Application.Json)
                    setBody(RefreshTokenRequest(refreshToken))
                }
            }
        } catch (_: FalhaNoRepositorio) {
        }
    }

    private suspend fun autenticar(bloco: suspend () -> AuthSession): AuthSession {
        val sessao = chamadaDeRede(bloco)
        armazenamento.salvar(sessao)
        return sessao
    }
}
