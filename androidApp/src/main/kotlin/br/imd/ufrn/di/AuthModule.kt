package br.imd.ufrn.di

import br.imd.ufrn.data.local.CacheDeRanking
import br.imd.ufrn.data.local.CacheDeRankingDataStore
import br.imd.ufrn.data.remoto.auth.AuthRepositoryRemoto
import br.imd.ufrn.data.remoto.ranking.RankingRepositoryRemoto
import br.imd.ufrn.domain.auth.AuthRepository
import br.imd.ufrn.domain.ranking.RankingRepository
import br.imd.ufrn.presentation.auth.AuthViewModel
import br.imd.ufrn.presentation.ranking.RankingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Frente B (Pablo): autenticação, sessão persistida e ranking.
 * Repositórios (interface do domínio -> implementação em data) e ViewModels.
 */
val authModule =
    module {
        single<AuthRepository> { AuthRepositoryRemoto(get(), get()) }
        single<CacheDeRanking> { CacheDeRankingDataStore(get()) }
        single<RankingRepository> { RankingRepositoryRemoto(get(), get()) }
        viewModelOf(::AuthViewModel)
        viewModel { (grupoId: String) -> RankingViewModel(grupoId, get()) }
    }
