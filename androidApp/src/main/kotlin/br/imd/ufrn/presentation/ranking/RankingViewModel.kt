package br.imd.ufrn.presentation.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.imd.ufrn.domain.FalhaNoRepositorio
import br.imd.ufrn.domain.ranking.Ranking
import br.imd.ufrn.domain.ranking.RankingRepository
import br.imd.ufrn.presentation.EstadoDaTela
import br.imd.ufrn.presentation.mensagemParaUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RankingViewModel(
    private val grupoId: String,
    private val repositorio: RankingRepository,
) : ViewModel() {
    private val _estado = MutableStateFlow<EstadoDaTela<List<Ranking>>>(EstadoDaTela.Carregando)
    val estado: StateFlow<EstadoDaTela<List<Ranking>>> = _estado.asStateFlow()

    private val _sessaoExpirada = MutableStateFlow(false)
    val sessaoExpirada: StateFlow<Boolean> = _sessaoExpirada.asStateFlow()

    init {
        carregar()
    }

    fun tentarDeNovo() {
        carregar()
    }

    fun carregar() {
        viewModelScope.launch {
            _estado.value = EstadoDaTela.Carregando
            try {
                val resultado = repositorio.carregar(grupoId)
                _estado.value =
                    if (resultado.itens.isEmpty()) {
                        EstadoDaTela.Vazio
                    } else {
                        EstadoDaTela.Sucesso(
                            dados = resultado.itens,
                            desatualizado = resultado.desatualizado,
                        )
                    }
            } catch (_: FalhaNoRepositorio.NaoAutenticado) {
                _sessaoExpirada.value = true
                _estado.value = EstadoDaTela.Erro("Sua sessão expirou. Entre novamente.")
            } catch (falha: FalhaNoRepositorio) {
                _estado.value = EstadoDaTela.Erro(falha.mensagemParaUsuario())
            }
        }
    }
}
