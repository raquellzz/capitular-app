package br.imd.ufrn.domain.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface ArmazenamentoDeSessao {
    /** A sessão atual; vira `null` quando ela é encerrada (logout ou renovação recusada). */
    val fluxoDaSessao: Flow<AuthSession?> get() = emptyFlow()

    suspend fun restaurar(): AuthSession?

    suspend fun salvar(sessao: AuthSession)

    suspend fun limpar()
}

interface AuthRepository {
    suspend fun login(
        identificador: String,
        senha: String,
    ): AuthSession

    suspend fun cadastrar(
        email: String,
        usuario: String,
        nome: String,
        senha: String,
    ): AuthSession

    suspend fun restaurarSessao(): AuthSession?

    /** Acompanha a sessão para a tela voltar ao login se ela acabar sozinha (token não renovado). */
    fun sessaoAtiva(): Flow<AuthSession?> = emptyFlow()

    suspend fun logout()
}
