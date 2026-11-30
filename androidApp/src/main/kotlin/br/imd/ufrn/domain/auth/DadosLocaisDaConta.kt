package br.imd.ufrn.domain.auth

/**
 * Dados guardados no aparelho que pertencem à conta logada (cópias do feed,
 * grupos, ranking, último grupo aberto). O logout apaga todos, para a próxima
 * pessoa que entrar no mesmo aparelho não ver os dados da anterior.
 */
fun interface DadosLocaisDaConta {
    suspend fun apagar()
}
