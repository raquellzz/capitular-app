package br.imd.ufrn.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.imd.ufrn.domain.ranking.Ranking
import br.imd.ufrn.presentation.EstadoDaTela
import br.imd.ufrn.presentation.components.RankingItem
import br.imd.ufrn.presentation.theme.CapitularTheme

@Composable
fun RankingScreen(
    estado: EstadoDaTela<List<Ranking>>,
    onTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        when (estado) {
            EstadoDaTela.Carregando ->
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

            EstadoDaTela.Vazio ->
                MensagemCentral(
                    titulo = "Nenhum ranking disponível",
                    mensagem = "As pontuações aparecerão quando o grupo registrar leituras.",
                    modifier = Modifier.align(Alignment.Center),
                )

            is EstadoDaTela.Sucesso ->
                ConteudoDoRanking(
                    rankings = estado.dados,
                    desatualizado = estado.desatualizado,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

            is EstadoDaTela.Erro ->
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MensagemCentral(
                        titulo = "Não foi possível carregar o ranking",
                        mensagem = estado.mensagem,
                    )
                    Button(onClick = onTentarDeNovo) {
                        Text("Tentar de novo")
                    }
                }
        }
    }
}

@Composable
fun RankingScreen(
    rankings: List<br.imd.ufrn.presentation.model.Ranking>,
    modifier: Modifier = Modifier,
) {
    val itens =
        rankings.map {
            Ranking(
                posicao = it.position,
                nome = it.name,
                usuario = it.name,
                paginasLidas = it.totalPages,
                checkIns = 0,
                sequenciaAtual = 0,
                avatarUrl = it.avatarUrl,
            )
        }
    RankingScreen(
        estado = if (itens.isEmpty()) EstadoDaTela.Vazio else EstadoDaTela.Sucesso(itens),
        onTentarDeNovo = {},
        modifier = modifier,
    )
}

@Composable
private fun ConteudoDoRanking(
    rankings: List<Ranking>,
    desatualizado: Boolean,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.widthIn(max = 720.dp).fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PLACAR DA SEMANA",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "Ranking de leitores",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                if (desatualizado) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            text = "Sem conexão. Exibindo o último ranking salvo.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        items(rankings) { ranking ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    RankingItem(
                        position = "${ranking.posicao}º",
                        name = ranking.nome,
                        scorePages = "${ranking.paginasLidas} pág.",
                        avatarUrl = ranking.avatarUrl,
                    )
                }
            }
        }
    }
}

@Composable
private fun MensagemCentral(
    titulo: String,
    mensagem: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RankingScreenFilledPreview() {
    CapitularTheme {
        RankingScreen(
            estado =
                EstadoDaTela.Sucesso(
                    listOf(
                        Ranking(1, "Bia Nunes", "bia", 340, 8, 7),
                        Ranking(2, "Ana Lima", "ana", 285, 6, 4),
                    ),
                ),
            onTentarDeNovo = {},
        )
    }
}
