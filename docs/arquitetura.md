# Arquitetura do Capitular

## Camadas

```mermaid
flowchart LR
    API[FastAPI e PostgreSQL]
    REMOTO[data remoto: Ktor e DTOs]
    LOCAL[data local: DataStore]
    DOMINIO[domain: entidades e repositórios]
    VM[presentation: ViewModels e StateFlow]
    UI[presentation: Jetpack Compose]
    DI[di: Koin]

    API <--> REMOTO
    REMOTO --> DOMINIO
    LOCAL --> DOMINIO
    DOMINIO --> VM
    VM --> UI
    DI -. fornece dependências .-> REMOTO
    DI -. fornece dependências .-> LOCAL
    DI -. fornece dependências .-> VM
```

O domínio contém entidades, contratos de repositório e falhas conhecidas. Ele não depende
de Android, Compose, Ktor, DataStore ou Koin. A camada de dados implementa esses contratos
e traduz detalhes externos para os tipos do domínio. A apresentação transforma os dados
em estados imutáveis consumidos pelas telas.

## Caminho de um dado

O ranking semanal percorre este caminho:

1. `RankingViewModel` solicita o grupo ao `RankingRepository`.
2. `RankingRepositoryRemoto` executa `GET groups/{id}/ranking` pelo cliente Ktor.
3. Os DTOs da resposta são convertidos para `domain.ranking.Ranking`.
4. O resultado é salvo no DataStore com a chave `ranking.<grupoId>`.
5. O ViewModel publica `EstadoDaTela.Sucesso` no `StateFlow`.
6. `RankingScreen` coleta o fluxo e renderiza a lista.
7. Sem conexão, o repositório devolve o cache com `desatualizado = true`.

A autenticação segue o mesmo sentido. Após login ou cadastro, a sessão é salva no
DataStore em `sessao.dados`. Na próxima abertura, `AuthViewModel` restaura essa sessão
antes de montar o grafo autenticado.

## StateFlow

`StateFlow` mantém sempre o estado mais recente e permite que a interface seja
reconstruída após rotação ou recomposição sem duplicar requisições. Os ViewModels expõem
estado somente para leitura e concentram validação, envio, retry e tradução de falhas.

As telas de dados usam quatro estados explícitos:

- `Carregando`
- `Vazio`
- `Sucesso`
- `Erro`

O `when` sem `else` exige que qualquer estado novo seja tratado na interface.

## DataStore

O DataStore guarda informações pequenas e duráveis:

- `sessao.*`: sessão autenticada
- `ranking.<grupoId>`: último ranking carregado
- `feed.grupoAtual`: último grupo aberto

Ele foi escolhido por oferecer operações assíncronas, consistência de escrita e integração
com coroutines. O cache permite abrir a sessão e consultar o último ranking mesmo após o
processo do aplicativo ser encerrado.

## Injeção de dependências

O Koin carrega três módulos:

- `dadosModule`: DataStore, sessão, cliente HTTP e carregador de fotos
- `feedModule`: grupos, feed, check-in e estatísticas
- `authModule`: autenticação, ranking e seus ViewModels

`App.kt` e o grafo de navegação obtêm os ViewModels com `koinViewModel()`. Cada
ViewModel recebe seus repositórios pelo construtor.
