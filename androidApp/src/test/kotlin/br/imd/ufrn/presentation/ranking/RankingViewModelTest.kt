package br.imd.ufrn.presentation.ranking

import app.cash.turbine.test
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.ranking.Ranking
import br.imd.ufrn.domain.ranking.RankingRepository
import br.imd.ufrn.domain.ranking.ResultadoDoRanking
import br.imd.ufrn.presentation.EstadoDaTela
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class RankingViewModelTest {
    private val repositorio = RankingRepositoryFalso()

    private fun TestScope.criarViewModel(): RankingViewModel {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        return RankingViewModel("g1", repositorio)
    }

    @AfterTest
    fun encerrar() = Dispatchers.resetMain()

    @Test
    fun rankingVaiDeCarregandoParaSucesso() =
        runTest {
            val viewModel = criarViewModel()

            viewModel.estado.test {
                assertEquals(EstadoDaTela.Carregando, awaitItem())
                val sucesso = assertIs<EstadoDaTela.Sucesso<List<Ranking>>>(awaitItem())
                assertEquals("Pablo", sucesso.dados.single().nome)
            }
        }

    @Test
    fun rankingComErroPodeTentarDeNovo() =
        runTest {
            repositorio.falha = FalhaNoRepositorio.SemConexao()
            val viewModel = criarViewModel()

            viewModel.estado.test {
                assertEquals(EstadoDaTela.Carregando, awaitItem())
                assertIs<EstadoDaTela.Erro>(awaitItem())

                repositorio.falha = null
                viewModel.tentarDeNovo()

                assertEquals(EstadoDaTela.Carregando, awaitItem())
                assertIs<EstadoDaTela.Sucesso<List<Ranking>>>(awaitItem())
            }
        }

    private class RankingRepositoryFalso : RankingRepository {
        var falha: FalhaNoRepositorio? = null

        override suspend fun carregar(grupoId: String): ResultadoDoRanking {
            falha?.let { throw it }
            return ResultadoDoRanking(listOf(Ranking(1, "Pablo", "pablo", 120, 3, 2)))
        }
    }
}
