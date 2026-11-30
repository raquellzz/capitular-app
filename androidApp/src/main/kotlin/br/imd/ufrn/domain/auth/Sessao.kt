package br.imd.ufrn.domain.auth

/** Usuário logado. */
data class CapitularUser(
    val id: String,
    val username: String,
    val displayName: String,
    val timezone: String,
    val createdAt: String,
)

/**
 * Tokens da sessão. O de acesso vale poucos minutos (15 no backend); o de
 * renovação vale dias e serve para pedir um novo token de acesso.
 */
data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val accessTokenExpiresAt: String,
)

data class AuthSession(
    val user: CapitularUser,
    val tokens: TokenPair,
)
