package br.imd.ufrn.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.domain.auth.CapitularUser
import br.imd.ufrn.domain.auth.TokenPair
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessaoPersistidaTest {
    @get:Rule
    val pasta = TemporaryFolder()

    @Test
    fun sessaoContinuaDisponivelEmNovaInstancia() =
        runTest {
            val dataStore =
                PreferenceDataStoreFactory.create(
                    scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
                    produceFile = { pasta.root.resolve("sessao.preferences_pb") },
                )
            val primeiraInstancia = SessaoPersistida(dataStore)
            primeiraInstancia.salvar(sessao)

            val novaInstancia = SessaoPersistida(dataStore)
            assertNull(novaInstancia.tokenDeAcesso())
            assertEquals(sessao, novaInstancia.restaurar())
            assertEquals("access-token", novaInstancia.tokenDeAcesso())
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
                        accessToken = "access-token",
                        refreshToken = "refresh-token",
                        tokenType = "bearer",
                        accessTokenExpiresAt = "2026-11-30T11:00:00Z",
                    ),
            )
    }
}
