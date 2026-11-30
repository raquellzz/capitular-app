package br.imd.ufrn.domain.auth

import br.imd.ufrn.auth.AuthSession

interface ArmazenamentoDeSessao {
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

    suspend fun logout()
}
