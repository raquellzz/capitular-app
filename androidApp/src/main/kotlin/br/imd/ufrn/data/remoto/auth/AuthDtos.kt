package br.imd.ufrn.data.remoto.auth

import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.auth.CapitularUser
import br.imd.ufrn.domain.auth.TokenPair
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Formatos da API de autenticação. Ficam na camada de dados; o domínio usa
// AuthSession, CapitularUser e TokenPair sem anotações de serialização.
// O mesmo formato é usado para guardar a sessão no DataStore.

@Serializable
internal data class UsuarioDto(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
    val timezone: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
internal data class TokensDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("access_token_expires_at") val accessTokenExpiresAt: String,
)

@Serializable
internal data class SessaoDto(
    val user: UsuarioDto,
    val tokens: TokensDto,
)

@Serializable
internal data class LoginRequest(
    val identifier: String,
    val password: String,
)

@Serializable
internal data class RegisterRequest(
    val email: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
    val password: String,
    val timezone: String = "America/Fortaleza",
)

@Serializable
internal data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

internal fun TokensDto.paraDominio() = TokenPair(accessToken, refreshToken, tokenType, accessTokenExpiresAt)

internal fun TokenPair.paraDto() = TokensDto(accessToken, refreshToken, tokenType, accessTokenExpiresAt)

internal fun SessaoDto.paraDominio() =
    AuthSession(
        user = CapitularUser(user.id, user.username, user.displayName, user.timezone, user.createdAt),
        tokens = tokens.paraDominio(),
    )

internal fun AuthSession.paraDto() =
    SessaoDto(
        user = UsuarioDto(user.id, user.username, user.displayName, user.timezone, user.createdAt),
        tokens = tokens.paraDto(),
    )
