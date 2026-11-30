package br.imd.ufrn.presentation

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.imd.ufrn.auth.AuthFormState
import br.imd.ufrn.domain.ranking.Ranking
import br.imd.ufrn.presentation.screens.AuthScreen
import br.imd.ufrn.presentation.screens.RankingScreen
import br.imd.ufrn.presentation.theme.CapitularTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class AuthRankingUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun loginValidoEnviaFormulario() {
        rule.setContent {
            CapitularTheme {
                var enviou by remember { mutableStateOf(false) }
                if (enviou) {
                    Text("Login enviado")
                } else {
                    AuthScreen(
                        state = AuthFormState(identifier = "pablo", password = "senha"),
                        onModeChange = {},
                        onIdentifierChange = {},
                        onEmailChange = {},
                        onUsernameChange = {},
                        onDisplayNameChange = {},
                        onPasswordChange = {},
                        onPasswordConfirmationChange = {},
                        onSubmit = { enviou = true },
                    )
                }
            }
        }

        rule.onNodeWithTag("auth-submit").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Login enviado").assertExists()
    }

    @Test
    fun loginInvalidoMostraErro() {
        rule.setContent {
            CapitularTheme {
                AuthScreen(
                    state = AuthFormState(errorMessage = "Usuário ou senha inválidos."),
                    onModeChange = {},
                    onIdentifierChange = {},
                    onEmailChange = {},
                    onUsernameChange = {},
                    onDisplayNameChange = {},
                    onPasswordChange = {},
                    onPasswordConfirmationChange = {},
                    onSubmit = {},
                )
            }
        }

        rule.onNodeWithText("Usuário ou senha inválidos.").assertExists()
    }

    @Test
    fun rankingMostraDadosECacheDesatualizado() {
        rule.setContent {
            CapitularTheme {
                RankingScreen(
                    estado =
                        EstadoDaTela.Sucesso(
                            dados = listOf(Ranking(1, "Pablo", "pablo", 120, 3, 2)),
                            desatualizado = true,
                        ),
                    onTentarDeNovo = {},
                )
            }
        }

        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Pablo"))
        rule.onNodeWithText("Pablo").assertExists()
        rule.onNodeWithText("120 pág.").assertExists()
        rule.onNodeWithText("Sem conexão. Exibindo o último ranking salvo.").assertExists()
    }

    @Test
    fun navegacaoAbreRankingEVolta() {
        rule.setContent {
            CapitularTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "inicio") {
                    composable("inicio") {
                        Button(onClick = { navController.navigate("ranking") }) {
                            Text("Abrir ranking")
                        }
                    }
                    composable("ranking") {
                        Button(onClick = { navController.popBackStack() }) {
                            Text("Voltar ao início")
                        }
                    }
                }
            }
        }

        rule.onNodeWithText("Abrir ranking").performClick()
        rule.onNodeWithText("Voltar ao início").assertExists().performClick()
        rule.onNodeWithText("Abrir ranking").assertExists()
    }
}
