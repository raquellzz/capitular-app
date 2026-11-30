package br.imd.ufrn

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import br.imd.ufrn.data.remoto.CarregadorDeFotos
import br.imd.ufrn.presentation.auth.AuthViewModel
import br.imd.ufrn.presentation.auth.EstadoDaSessao
import br.imd.ufrn.presentation.components.LocalCarregadorDeFotos
import br.imd.ufrn.presentation.navigation.CapitularNavHost
import br.imd.ufrn.presentation.tema.TemaViewModel
import br.imd.ufrn.presentation.tema.escuro
import br.imd.ufrn.presentation.theme.CapitularTheme
import br.imd.ufrn.presentation.theme.ControleDeTema
import br.imd.ufrn.presentation.theme.LocalControleDeTema
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val temaViewModel = koinViewModel<TemaViewModel>()
    val tema by temaViewModel.tema.collectAsStateWithLifecycle()
    val escuro = tema.escuro(sistemaEscuro = isSystemInDarkTheme())
    BarrasDoSistema(escuro)

    CapitularTheme(darkTheme = escuro) {
      CompositionLocalProvider(
          LocalControleDeTema provides ControleDeTema(escuro = escuro, alternar = { temaViewModel.alternar(escuro) }),
      ) {
        val navController = rememberNavController()
        val authViewModel = koinViewModel<AuthViewModel>()
        val estadoDaSessao by authViewModel.sessao.collectAsStateWithLifecycle()
        val carregadorDeFotos = koinInject<CarregadorDeFotos>()

        when (val estado = estadoDaSessao) {
            EstadoDaSessao.Carregando ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

            EstadoDaSessao.Desconectado ->
                CompositionLocalProvider(LocalCarregadorDeFotos provides carregadorDeFotos) {
                    CapitularNavHost(
                        navController = navController,
                        authViewModel = authViewModel,
                        session = null,
                    )
                }

            is EstadoDaSessao.Autenticado ->
                CompositionLocalProvider(LocalCarregadorDeFotos provides carregadorDeFotos) {
                    CapitularNavHost(
                        navController = navController,
                        authViewModel = authViewModel,
                        session = estado.sessao,
                    )
                }
        }
      }
    }
}

/** Ícones da barra de status e de navegação legíveis no tema do app (e não no do sistema). */
@Composable
private fun BarrasDoSistema(escuro: Boolean) {
    val activity = LocalContext.current as? ComponentActivity ?: return
    LaunchedEffect(escuro) {
        val estilo = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { escuro }
        activity.enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
    }
}
