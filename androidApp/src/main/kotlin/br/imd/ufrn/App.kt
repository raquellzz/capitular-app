package br.imd.ufrn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import br.imd.ufrn.data.remoto.CarregadorDeFotos
import br.imd.ufrn.presentation.auth.AuthViewModel
import br.imd.ufrn.presentation.auth.EstadoDaSessao
import br.imd.ufrn.presentation.components.LocalCarregadorDeFotos
import br.imd.ufrn.presentation.navigation.CapitularNavHost
import br.imd.ufrn.presentation.theme.CapitularTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    CapitularTheme {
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
