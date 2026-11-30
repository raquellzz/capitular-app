package br.imd.ufrn.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.imd.ufrn.domain.preferencias.PreferenciaDeTema
import br.imd.ufrn.domain.preferencias.Tema
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Tema escolhido, na chave `app.tema`. O prefixo `app.` fica de fora da limpeza do
 * logout (que apaga `feed.*`, `ranking.*` e a sessão), porque a escolha é do aparelho.
 */
class PreferenciaDeTemaLocal(
    private val dataStore: DataStore<Preferences>,
) : PreferenciaDeTema {
    private val chave = stringPreferencesKey("app.tema")

    override val tema: Flow<Tema> =
        dataStore.data.map { preferencias ->
            preferencias[chave]?.let { nome -> Tema.entries.firstOrNull { it.name == nome } } ?: Tema.SISTEMA
        }

    override suspend fun definir(tema: Tema) {
        dataStore.edit { it[chave] = tema.name }
    }
}
