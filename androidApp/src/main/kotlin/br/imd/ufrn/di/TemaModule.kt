package br.imd.ufrn.di

import br.imd.ufrn.data.local.PreferenciaDeTemaLocal
import br.imd.ufrn.domain.preferencias.PreferenciaDeTema
import br.imd.ufrn.presentation.tema.TemaViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Preferências do aparelho que valem para qualquer conta, como o tema. */
val temaModule =
    module {
        single<PreferenciaDeTema> { PreferenciaDeTemaLocal(get()) }
        viewModelOf(::TemaViewModel)
    }
