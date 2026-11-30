package br.imd.ufrn.presentation.tema

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import br.imd.ufrn.data.local.CacheLocal
import br.imd.ufrn.data.local.PreferenciaDeTemaLocal
import br.imd.ufrn.domain.preferencias.PreferenciaDeTema
import br.imd.ufrn.domain.preferencias.Tema
import br.imd.ufrn.presentation.components.BotaoDeTema
import br.imd.ufrn.presentation.theme.CapitularTheme
import br.imd.ufrn.presentation.theme.ControleDeTema
import br.imd.ufrn.presentation.theme.LocalControleDeTema
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class TemaTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun encerrar() = Dispatchers.resetMain()

    @Test
    fun textoForaDeSurfaceUsaACorDoTemaEscuroENaoPreto() {
        var corDoTexto = Color.Unspecified
        var corEsperada = Color.Unspecified
        rule.setContent {
            CapitularTheme(darkTheme = true) {
                corDoTexto = LocalContentColor.current
                corEsperada = MaterialTheme.colorScheme.onBackground
            }
        }

        assertEquals(corEsperada, corDoTexto)
        assertTrue(corDoTexto != Color.Black)
    }

    @Test
    fun botaoDeTemaAlternaEDizOQueVaiFazer() {
        var alternou = false
        rule.setContent {
            CapitularTheme(darkTheme = false) {
                CompositionLocalProvider(LocalControleDeTema provides ControleDeTema(escuro = false, alternar = { alternou = true })) {
                    BotaoDeTema()
                }
            }
        }

        rule.onNodeWithContentDescription("Usar tema escuro").performClick()
        assertTrue(alternou)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun viewModelSegueOSistemaEAlternaParaOOpostoDoQueEstaNaTela() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val preferencia =
                object : PreferenciaDeTema {
                    override val tema = MutableStateFlow(Tema.SISTEMA)

                    override suspend fun definir(tema: Tema) {
                        this.tema.value = tema
                    }
                }
            val viewModel = TemaViewModel(preferencia)
            advanceUntilIdle()
            assertEquals(Tema.SISTEMA, viewModel.tema.value)
            assertEquals(true, viewModel.tema.value.escuro(sistemaEscuro = true))

            viewModel.alternar(escuroAgora = true)
            advanceUntilIdle()
            assertEquals(Tema.CLARO, viewModel.tema.value)

            viewModel.alternar(escuroAgora = false)
            advanceUntilIdle()
            assertEquals(Tema.ESCURO, viewModel.tema.value)
        }

    @Test
    fun escolhaDeTemaFicaGuardadaESobreviveAoLogout() =
        runTest {
            val pasta: File = Files.createTempDirectory("tema").toFile()
            val escopo = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val dataStore = PreferenceDataStoreFactory.create(scope = escopo) { File(pasta, "tema.preferences_pb") }
            val preferencia = PreferenciaDeTemaLocal(dataStore)
            assertEquals(Tema.SISTEMA, preferencia.tema.first())

            preferencia.definir(Tema.ESCURO)
            CacheLocal(dataStore).apagar() // o que o logout faz com os dados da conta

            assertEquals(Tema.ESCURO, PreferenciaDeTemaLocal(dataStore).tema.first())
            escopo.cancel()
            pasta.deleteRecursively()
        }
}
