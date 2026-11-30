package br.imd.ufrn.presentation.tema

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.imd.ufrn.domain.preferencias.PreferenciaDeTema
import br.imd.ufrn.domain.preferencias.Tema
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tema do app. Começa seguindo o sistema; o botão alterna entre claro e escuro. */
class TemaViewModel(
    private val preferencia: PreferenciaDeTema,
) : ViewModel() {
    val tema: StateFlow<Tema> =
        preferencia.tema.stateIn(viewModelScope, SharingStarted.Eagerly, Tema.SISTEMA)

    /** Troca para o oposto do que está na tela agora (que pode vir do sistema). */
    fun alternar(escuroAgora: Boolean) {
        viewModelScope.launch { preferencia.definir(if (escuroAgora) Tema.CLARO else Tema.ESCURO) }
    }
}

/** Resolve o tema escolhido em claro/escuro, usando o modo do aparelho para [Tema.SISTEMA]. */
fun Tema.escuro(sistemaEscuro: Boolean): Boolean =
    when (this) {
        Tema.SISTEMA -> sistemaEscuro
        Tema.CLARO -> false
        Tema.ESCURO -> true
    }
