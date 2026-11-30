package br.imd.ufrn.domain.preferencias

import kotlinx.coroutines.flow.Flow

/** Tema escolhido pelo usuário. [SISTEMA] segue o modo claro/escuro do aparelho. */
enum class Tema {
    SISTEMA,
    CLARO,
    ESCURO,
}

/** Guarda a escolha de tema no aparelho. Não é apagada no logout: é do aparelho, não da conta. */
interface PreferenciaDeTema {
    val tema: Flow<Tema>

    suspend fun definir(tema: Tema)
}
