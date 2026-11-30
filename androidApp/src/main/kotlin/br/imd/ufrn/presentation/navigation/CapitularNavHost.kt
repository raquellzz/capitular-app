package br.imd.ufrn.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import br.imd.ufrn.domain.auth.AuthSession
import br.imd.ufrn.presentation.auth.AuthViewModel
import br.imd.ufrn.presentation.grupo.GrupoRota
import br.imd.ufrn.presentation.grupo.MeusGruposRota
import br.imd.ufrn.presentation.ranking.RankingViewModel
import br.imd.ufrn.presentation.screens.AuthScreen
import br.imd.ufrn.presentation.screens.CheckInRota
import br.imd.ufrn.presentation.screens.FeedRota
import br.imd.ufrn.presentation.screens.RankingScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CapitularNavHost(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    session: AuthSession?,
) {
    val authForm by authViewModel.formulario.collectAsStateWithLifecycle()

    fun abrirAba(destino: Any) =
        navController.navigate(destino) {
            popUpTo<FeedDestination>()
            launchSingleTop = true
        }

    fun voltarAoFeed() {
        if (!navController.popBackStack<FeedDestination>(inclusive = false)) {
            navController.navigate(GrupoDestination) { launchSingleTop = true }
        }
    }

    fun abrirLogin() {
        authViewModel.logout()
        navController.navigate(AuthDestination) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (session == null) AuthDestination else GrupoDestination,
    ) {
        composable<AuthDestination> {
            LaunchedEffect(session) {
                if (session != null) {
                    navController.navigate(GrupoDestination) {
                        popUpTo<AuthDestination> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            AuthScreen(
                state = authForm,
                onModeChange = authViewModel::alterarModo,
                onIdentifierChange = authViewModel::alterarIdentificador,
                onEmailChange = authViewModel::alterarEmail,
                onUsernameChange = authViewModel::alterarUsuario,
                onDisplayNameChange = authViewModel::alterarNome,
                onPasswordChange = authViewModel::alterarSenha,
                onPasswordConfirmationChange = authViewModel::alterarConfirmacao,
                onSubmit = authViewModel::enviar,
            )
        }

        composable<GrupoDestination> {
            GrupoRota(
                viewModel = koinViewModel(),
                onGrupoPronto = { grupo ->
                    navController.navigate(FeedDestination(grupo.id, grupo.nome)) {
                        popUpTo<GrupoDestination> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onSair = ::abrirLogin,
            )
        }

        composable<FeedDestination> { entrada ->
            val feed = entrada.toRoute<FeedDestination>()
            AdaptiveMainScaffold(
                selectedDestination = MainDestination.FEED,
                onFeedClick = {},
                onRankingClick = { abrirAba(RankingDestination(feed.grupoId)) },
                onGruposClick = { abrirAba(GruposDestination(feed.grupoId)) },
            ) { contentModifier ->
                FeedRota(
                    viewModel = koinViewModel { parametersOf(feed.grupoId) },
                    userName = session?.user?.displayName ?: "Leitor",
                    nomeDoGrupo = feed.grupoNome,
                    onAbrirGrupos = { abrirAba(GruposDestination(feed.grupoId)) },
                    onLogout = ::abrirLogin,
                    onNovoCheckInClick = { navController.navigate(CheckInDestination(feed.grupoId)) },
                    modifier = contentModifier,
                )
            }
        }

        composable<RankingDestination> { entrada ->
            val ranking = entrada.toRoute<RankingDestination>()
            val viewModel =
                koinViewModel<RankingViewModel> {
                    parametersOf(ranking.grupoId)
                }
            val estado by viewModel.estado.collectAsStateWithLifecycle()
            val sessaoExpirada by viewModel.sessaoExpirada.collectAsStateWithLifecycle()
            LaunchedEffect(sessaoExpirada) {
                if (sessaoExpirada) abrirLogin()
            }
            AdaptiveMainScaffold(
                selectedDestination = MainDestination.RANKING,
                onFeedClick = { voltarAoFeed() },
                onRankingClick = {},
                onGruposClick = { abrirAba(GruposDestination(ranking.grupoId)) },
            ) { contentModifier ->
                RankingScreen(
                    estado = estado,
                    onTentarDeNovo = viewModel::tentarDeNovo,
                    modifier = contentModifier,
                )
            }
        }

        composable<GruposDestination> { entrada ->
            val grupos = entrada.toRoute<GruposDestination>()
            AdaptiveMainScaffold(
                selectedDestination = MainDestination.GRUPOS,
                onFeedClick = { voltarAoFeed() },
                onRankingClick = { abrirAba(RankingDestination(grupos.grupoId)) },
                onGruposClick = {},
            ) { contentModifier ->
                MeusGruposRota(
                    viewModel = koinViewModel { parametersOf(grupos.grupoId) },
                    onAbrirFeed = { grupo ->
                        navController.navigate(FeedDestination(grupo.id, grupo.nome)) {
                            popUpTo<FeedDestination> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onEscolherGrupo = {
                        navController.navigate(GrupoDestination) {
                            popUpTo<FeedDestination> { inclusive = true }
                        }
                    },
                    modifier = contentModifier,
                )
            }
        }

        composable<CheckInDestination>(
            deepLinks =
                listOf(
                    navDeepLink<CheckInDestination>(basePath = CHECK_IN_DEEP_LINK),
                ),
        ) { entrada ->
            val checkIn = entrada.toRoute<CheckInDestination>()
            CheckInRota(
                viewModel = koinViewModel { parametersOf(checkIn.grupoId) },
                onVoltar = { navController.popBackStack() },
                onSalvo = { navController.popBackStack() },
            )
        }
    }
}
