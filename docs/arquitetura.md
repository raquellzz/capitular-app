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

- `sessao.dados`: sessão autenticada (usuário e tokens)
- `ranking.<grupoId>`: último ranking carregado
- `feed.checkins.<grupoId>`: primeira página do feed de cada grupo
- `feed.grupos` e `feed.membros.<grupoId>`: grupos do usuário e seus membros
- `feed.estatisticas`: números do cartão "Sua sequência"
- `feed.grupoAtual`: último grupo aberto

Ele foi escolhido porque os dados são poucos e sempre lidos e gravados inteiros: não há
consultas, filtros nem relações que justifiquem um banco (Room ou SQLDelight), com esquema e
migrações. As operações são assíncronas, com coroutines, e cada resposta vira JSON junto com
a hora em que chegou do servidor.

Os caches do feed, dos grupos e das estatísticas seguem o padrão Decorator: cada repositório
remoto é envolvido por um repositório com cache que tem a mesma interface do domínio. Com
conexão, guarda cada resposta; sem conexão, devolve a última cópia marcada como
desatualizada, e a tela avisa. Outras falhas (como erro 500) não usam o cache, para a tela
mostrar o erro certo.

No logout, a sessão e todas as cópias da conta (`feed.*` e `ranking.*`) são apagadas, para a
próxima pessoa que entrar no mesmo aparelho não ver os dados da anterior.

## Sessão e renovação do token

O token de acesso do backend vale 15 minutos; o de renovação, 30 dias. O cliente Ktor envia o
token de acesso em toda requisição e, ao receber 401, pede um novo em `auth/refresh`, guarda o
par novo e repete a requisição. Como o backend invalida o token de renovação a cada uso, só uma
renovação acontece por vez: as requisições que recebem 401 juntas esperam e reaproveitam o
token novo. Se o servidor recusar a renovação, a sessão é encerrada e o app volta ao login com
o aviso "Sua sessão expirou". Sem rede, a sessão é mantida e as telas usam o cache.

## Injeção de dependências

O Koin carrega três módulos:

- `dadosModule`: DataStore, sessão, cliente HTTP e carregador de fotos
- `feedModule`: grupos, feed, check-in e estatísticas
- `authModule`: autenticação, ranking e seus ViewModels

`App.kt` e o grafo de navegação obtêm os ViewModels com `koinViewModel()`. Cada
ViewModel recebe seus repositórios pelo construtor.
