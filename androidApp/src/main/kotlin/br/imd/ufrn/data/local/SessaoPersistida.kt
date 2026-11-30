package br.imd.ufrn.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.imd.ufrn.auth.AuthSession
import br.imd.ufrn.data.remoto.JsonDaApi
import br.imd.ufrn.data.remoto.ProvedorDeToken
import br.imd.ufrn.domain.auth.ArmazenamentoDeSessao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class SessaoPersistida(
    private val dataStore: DataStore<Preferences>,
) : ArmazenamentoDeSessao,
    ProvedorDeToken {
    private val chave = stringPreferencesKey("sessao.dados")
    private val mutex = Mutex()

    @Volatile
    private var sessaoAtual: AuthSession? = null

    @Volatile
    private var carregada = false

    override suspend fun restaurar(): AuthSession? =
        mutex.withLock {
            if (!carregada) {
                sessaoAtual =
                    dataStore.data.first()[chave]?.let { dados ->
                        runCatching { JsonDaApi.decodeFromString<AuthSession>(dados) }.getOrNull()
                    }
                carregada = true
            }
            sessaoAtual
        }

    override suspend fun salvar(sessao: AuthSession) {
        mutex.withLock {
            dataStore.edit { preferencias ->
                preferencias[chave] = JsonDaApi.encodeToString(sessao)
            }
            sessaoAtual = sessao
            carregada = true
        }
    }

    override suspend fun limpar() {
        mutex.withLock {
            dataStore.edit { preferencias -> preferencias.remove(chave) }
            sessaoAtual = null
            carregada = true
        }
    }

    override fun tokenDeAcesso(): String? = sessaoAtual?.tokens?.accessToken
}
