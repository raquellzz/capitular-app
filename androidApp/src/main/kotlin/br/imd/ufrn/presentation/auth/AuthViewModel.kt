package br.imd.ufrn.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.imd.ufrn.auth.AuthFormState
import br.imd.ufrn.auth.AuthMode
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.auth.AuthRepository
import br.imd.ufrn.presentation.mensagemParaUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EstadoDaSessao {
    data object Carregando : EstadoDaSessao

    data object Desconectado : EstadoDaSessao

    data class Autenticado(
        val sessao: AuthSession,
    ) : EstadoDaSessao
}

class AuthViewModel(
    private val repositorio: AuthRepository,
) : ViewModel() {
    private val _formulario = MutableStateFlow(AuthFormState())
    val formulario: StateFlow<AuthFormState> = _formulario.asStateFlow()

    private val _sessao = MutableStateFlow<EstadoDaSessao>(EstadoDaSessao.Carregando)
    val sessao: StateFlow<EstadoDaSessao> = _sessao.asStateFlow()

    init {
        restaurarSessao()
    }

    fun alterarModo(modo: AuthMode) {
        _formulario.value = AuthFormState(mode = modo)
    }

    fun alterarIdentificador(valor: String) = atualizar { copy(identifier = valor, errorMessage = null) }

    fun alterarEmail(valor: String) = atualizar { copy(email = valor, errorMessage = null) }

    fun alterarUsuario(valor: String) = atualizar { copy(username = valor, errorMessage = null) }

    fun alterarNome(valor: String) = atualizar { copy(displayName = valor, errorMessage = null) }

    fun alterarSenha(valor: String) = atualizar { copy(password = valor, errorMessage = null) }

    fun alterarConfirmacao(valor: String) = atualizar { copy(passwordConfirmation = valor, errorMessage = null) }

    fun enviar() {
        val atual = _formulario.value
        val erro = atual.validationMessage()
        if (erro != null) {
            _formulario.value = atual.copy(errorMessage = erro)
            return
        }
        if (atual.isSubmitting) return
        viewModelScope.launch {
            _formulario.value = atual.copy(isSubmitting = true, errorMessage = null)
            try {
                val sessao =
                    when (atual.mode) {
                        AuthMode.LOGIN -> repositorio.login(atual.identifier, atual.password)
                        AuthMode.REGISTER ->
                            repositorio.cadastrar(
                                email = atual.email,
                                usuario = atual.username,
                                nome = atual.displayName,
                                senha = atual.password,
                            )
                    }
                _formulario.value = AuthFormState()
                _sessao.value = EstadoDaSessao.Autenticado(sessao)
            } catch (_: FalhaNoRepositorio.NaoAutenticado) {
                _formulario.value =
                    atual.copy(
                        isSubmitting = false,
                        errorMessage = "Usuário ou senha inválidos.",
                    )
            } catch (falha: FalhaNoRepositorio.RespostaInvalida) {
                _formulario.value =
                    atual.copy(
                        isSubmitting = false,
                        // 409: o backend recusa e-mail ou nome de usuário já cadastrado.
                        errorMessage =
                            if (falha.status == 409) "E-mail ou nome de usuário já cadastrado." else falha.mensagemParaUsuario(),
                    )
            } catch (falha: FalhaNoRepositorio) {
                _formulario.value =
                    atual.copy(
                        isSubmitting = false,
                        errorMessage = falha.mensagemParaUsuario(),
                    )
            }
        }
    }

    fun logout() {
        _formulario.value = AuthFormState()
        _sessao.value = EstadoDaSessao.Desconectado
        viewModelScope.launch {
            repositorio.logout()
        }
    }

    private fun restaurarSessao() {
        viewModelScope.launch {
            _sessao.value =
                repositorio.restaurarSessao()?.let(EstadoDaSessao::Autenticado)
                    ?: EstadoDaSessao.Desconectado
            // Se a sessão acabar sozinha (o servidor recusou renovar o token), volta ao login.
            repositorio.sessaoAtiva().collect { sessao ->
                if (sessao == null && _sessao.value is EstadoDaSessao.Autenticado) {
                    _formulario.value = AuthFormState(errorMessage = "Sua sessão expirou. Entre de novo para continuar.")
                    _sessao.value = EstadoDaSessao.Desconectado
                }
            }
        }
    }

    private fun atualizar(transformacao: AuthFormState.() -> AuthFormState) {
        _formulario.value = _formulario.value.transformacao()
    }
}
