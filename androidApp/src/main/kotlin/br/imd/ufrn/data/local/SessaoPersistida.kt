package br.imd.ufrn.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.imd.ufrn.data.remoto.JsonDaApi
import br.imd.ufrn.data.remoto.SessaoRenovavel
import br.imd.ufrn.data.remoto.auth.SessaoDto
import br.imd.ufrn.data.remoto.auth.paraDominio
import br.imd.ufrn.data.remoto.auth.paraDto
import br.imd.ufrn.domain.auth.ArmazenamentoDeSessao
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.auth.TokenPair
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sessão guardada no DataStore (chave `sessao.dados`), para o app abrir já logado.
 * Também entrega o token ao cliente HTTP e guarda os tokens renovados por ele.
 */
class SessaoPersistida(
    private val dataStore: DataStore<Preferences>,
) : ArmazenamentoDeSessao,
    SessaoRenovavel {
    private val chave = stringPreferencesKey("sessao.dados")
    private val mutex = Mutex()

    private val _sessao = MutableStateFlow<AuthSession?>(null)
    override val fluxoDaSessao: StateFlow<AuthSession?> = _sessao.asStateFlow()

    @Volatile
    private var carregada = false

    override suspend fun restaurar(): AuthSession? =
        mutex.withLock {
            if (!carregada) {
                _sessao.value =
                    dataStore.data.first()[chave]?.let { dados ->
                        runCatching { JsonDaApi.decodeFromString(SessaoDto.serializer(), dados).paraDominio() }.getOrNull()
                    }
                carregada = true
            }
            _sessao.value
        }

    override suspend fun salvar(sessao: AuthSession) {
        mutex.withLock {
            dataStore.edit { preferencias ->
                preferencias[chave] = JsonDaApi.encodeToString(SessaoDto.serializer(), sessao.paraDto())
            }
            _sessao.value = sessao
            carregada = true
        }
    }

    override suspend fun limpar() {
        mutex.withLock {
            dataStore.edit { preferencias -> preferencias.remove(chave) }
            _sessao.value = null
            carregada = true
        }
    }

    override fun tokenDeAcesso(): String? = _sessao.value?.tokens?.accessToken

    override fun tokenDeRenovacao(): String? = _sessao.value?.tokens?.refreshToken

    override suspend fun renovada(tokens: TokenPair) {
        val atual = _sessao.value ?: return
        salvar(atual.copy(tokens = tokens))
    }

    override suspend fun expirou() = limpar()
}
