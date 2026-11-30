package br.imd.ufrn.presentation.auth

import app.cash.turbine.test
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.auth.CapitularUser
import br.imd.ufrn.domain.auth.TokenPair
import br.imd.ufrn.auth.AuthMode
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.auth.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val repositorio = AuthRepositoryFalso()

    private fun TestScope.criarViewModel(): AuthViewModel {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        return AuthViewModel(repositorio)
    }

    @AfterTest
    fun encerrar() = Dispatchers.resetMain()

    @Test
    fun loginComSucessoAutenticaASessao() =
        runTest {
            val viewModel = criarViewModel()

            viewModel.sessao.test {
                assertEquals(EstadoDaSessao.Carregando, awaitItem())
                assertEquals(EstadoDaSessao.Desconectado, awaitItem())

                viewModel.alterarIdentificador("pablo")
                viewModel.alterarSenha("senha")
                viewModel.enviar()

                val autenticado = assertIs<EstadoDaSessao.Autenticado>(awaitItem())
                assertEquals("Pablo", autenticado.sessao.user.displayName)
            }
        }

    @Test
    fun loginComErroMostraMensagemEMantemDesconectado() =
        runTest {
            repositorio.falha = FalhaNoRepositorio.NaoAutenticado()
            val viewModel = criarViewModel()

            viewModel.formulario.test {
                awaitItem()
                viewModel.alterarIdentificador("pablo")
                awaitItem()
                viewModel.alterarSenha("errada")
                awaitItem()
                viewModel.enviar()
                awaitItem()
                val formulario = awaitItem()
                assertEquals("Usuário ou senha inválidos.", formulario.errorMessage)
                assertEquals(false, formulario.isSubmitting)
            }
            assertEquals(EstadoDaSessao.Desconectado, viewModel.sessao.value)
        }

    @Test
    fun cadastroComEmailOuUsuarioRepetidoMostraMensagemClara() =
        runTest {
            repositorio.falha = FalhaNoRepositorio.RespostaInvalida(status = 409)
            val viewModel = criarViewModel()
            advanceUntilIdle()

            viewModel.alterarModo(AuthMode.REGISTER)
            viewModel.alterarNome("Pablo Paiva")
            viewModel.alterarUsuario("pablo")
            viewModel.alterarEmail("pablo@example.com")
            viewModel.alterarSenha("senha-segura")
            viewModel.alterarConfirmacao("senha-segura")
            viewModel.enviar()
            advanceUntilIdle()

            assertEquals("E-mail ou nome de usuário já cadastrado.", viewModel.formulario.value.errorMessage)
        }

    @Test
    fun sessaoQueExpiraSozinhaVoltaParaOLoginComAviso() =
        runTest {
            repositorio.sessaoSalva = sessao
            repositorio.fluxo.value = sessao
            val viewModel = criarViewModel()
            advanceUntilIdle()
            assertIs<EstadoDaSessao.Autenticado>(viewModel.sessao.value)

            repositorio.fluxo.value = null // o servidor recusou renovar o token
            advanceUntilIdle()

            assertEquals(EstadoDaSessao.Desconectado, viewModel.sessao.value)
            assertEquals("Sua sessão expirou. Entre de novo para continuar.", viewModel.formulario.value.errorMessage)
        }

    private class AuthRepositoryFalso : AuthRepository {
        var falha: FalhaNoRepositorio? = null
        var sessaoSalva: AuthSession? = null
        val fluxo = MutableStateFlow<AuthSession?>(null)

        override fun sessaoAtiva(): Flow<AuthSession?> = fluxo

        override suspend fun login(
            identificador: String,
            senha: String,
        ): AuthSession {
            falha?.let { throw it }
            sessaoSalva = sessao
            return sessao
        }

        override suspend fun cadastrar(
            email: String,
            usuario: String,
            nome: String,
            senha: String,
        ): AuthSession = login(usuario, senha)

        override suspend fun restaurarSessao(): AuthSession? = sessaoSalva

        override suspend fun logout() {
            sessaoSalva = null
        }
    }

    private companion object {
        val sessao =
            AuthSession(
                user =
                    CapitularUser(
                        id = "u1",
                        username = "pablo",
                        displayName = "Pablo",
                        timezone = "America/Fortaleza",
                        createdAt = "2026-11-30T10:00:00Z",
                    ),
                tokens =
                    TokenPair(
                        accessToken = "access",
                        refreshToken = "refresh",
                        tokenType = "bearer",
                        accessTokenExpiresAt = "2026-11-30T11:00:00Z",
                    ),
            )
    }
}
