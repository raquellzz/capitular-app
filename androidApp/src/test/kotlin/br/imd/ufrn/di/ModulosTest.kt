package br.imd.ufrn.di

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import br.imd.ufrn.domain.auth.AuthRepository
import br.imd.ufrn.domain.ranking.RankingRepository
import br.imd.ufrn.domain.feed.FeedRepository
import br.imd.ufrn.domain.grupo.GrupoRepository
import br.imd.ufrn.presentation.auth.AuthViewModel
import br.imd.ufrn.presentation.tema.TemaViewModel
import br.imd.ufrn.presentation.checkin.CheckInViewModel
import br.imd.ufrn.presentation.feed.FeedViewModel
import br.imd.ufrn.presentation.grupo.GrupoViewModel
import br.imd.ufrn.presentation.grupo.MeusGruposViewModel
import br.imd.ufrn.presentation.ranking.RankingViewModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.test.KoinTest
import org.koin.test.get
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class ModulosTest : KoinTest {
    @Before
    fun iniciar() {
        startKoin {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(modulosDoApp)
        }
    }

    @After
    fun encerrar() {
        stopKoin()
    }

    @Test
    fun resolveRepositoriosEViewModelsDeAuthERanking() {
        assertNotNull(get<AuthRepository>())
        assertNotNull(get<RankingRepository>())
        assertNotNull(get<AuthViewModel>())
        assertNotNull(get<RankingViewModel> { parametersOf("grupo-1") })
    }

    @Test
    fun resolveRepositoriosEViewModelsDeGruposFeedECheckIn() {
        assertNotNull(get<GrupoRepository>())
        assertNotNull(get<FeedRepository>())
        assertNotNull(get<GrupoViewModel>())
        assertNotNull(get<MeusGruposViewModel> { parametersOf("grupo-1") })
        assertNotNull(get<FeedViewModel> { parametersOf("grupo-1") })
        // Pelo deep link o grupo chega nulo.
        assertNotNull(get<CheckInViewModel> { parametersOf(null) })
    }

    @Test
    fun resolveOViewModelDoTema() {
        assertNotNull(get<TemaViewModel>())
    }
}
