package br.imd.ufrn.presentation.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.imd.ufrn.presentation.theme.LocalControleDeTema

/**
 * Alterna entre tema claro e escuro. Mostra a lua no claro e o sol no escuro.
 * Sem controle de tema (testes e previews), não aparece.
 */
@Composable
fun BotaoDeTema(modifier: Modifier = Modifier) {
    val controle = LocalControleDeTema.current ?: return
    val descricao = if (controle.escuro) "Usar tema claro" else "Usar tema escuro"
    IconButton(
        onClick = controle.alternar,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = descricao },
    ) {
        // O ícone é decorativo: o leitor de tela anuncia só a descrição do botão.
        Text(if (controle.escuro) "☀️" else "🌙", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
    }
}
