# Capitular

**Leitura é melhor em grupo.** O Capitular é um aplicativo Android para grupos de amigos
manterem o hábito de leitura juntos: cada pessoa registra o que leu com uma foto, o grupo
acompanha as leituras num feed, e um ranking semanal mostra quem está lendo mais.

Projeto da disciplina DIM0524 (UFRN), feito em Kotlin com Jetpack Compose. O backend é
uma API própria em FastAPI, no repositório [`capitular-api`](https://github.com/raquellzz/capitular-api).

| Integrante | Matrícula |
|---|---|
| Pablo Deyvid de Paiva | 20260001713 |
| Raquel da Costa Freire | 20260073006 |

## O que o app faz

- **Conta:** cadastro e login. A sessão fica salva, e o token é renovado sozinho.
- **Grupos:** criar um grupo (com descrição), entrar por código de convite, ver membros e
  quem é admin, trocar de grupo e sair. O grupo ativo aparece no topo do feed.
- **Feed:** as leituras do grupo vindas do backend, com foto, páginas e há quanto tempo,
  além da sua sequência de dias lendo.
- **Check-in:** registrar uma leitura com livro, páginas, nota e foto (seletor de fotos do
  Android, sem pedir permissão).
- **Ranking:** placar semanal do grupo por páginas lidas.
- **Sem rede:** o app mostra a última cópia do feed, dos grupos e do ranking guardada no
  aparelho e avisa que ela pode estar desatualizada.
- **Tema claro e escuro**, com botão para alternar (🌙/☀️). Layout adaptado a telas
  largas e suporte a leitor de tela.

**Limitação conhecida:** registrar uma leitura exige conexão. A fila de check-ins offline
(história US04) ficou para uma próxima versão.

## Testar numa máquina local

O app precisa do backend rodando no mesmo computador. O caminho mais rápido é o emulador
com o APK da release (cerca de 15 minutos na primeira vez).

### Pré-requisitos

- [Docker](https://docs.docker.com/get-docker/) com Docker Compose
- [Android Studio](https://developer.android.com/studio), que traz o Android SDK, o
  emulador e o `adb`
- No Linux, virtualização (KVM) habilitada para o emulador
- Para compilar a partir do código: JDK 17 ou mais recente

### 1. Subir o backend

```shell
git clone https://github.com/raquellzz/capitular-api.git
cd capitular-api
docker compose up --build -d
curl http://localhost:8000/health/ready   # deve responder {"status":"ok",...}
```

A API fica em `http://localhost:8000` e a documentação interativa (Swagger) em
`http://localhost:8000/docs`. Para desligar sem apagar os dados: `docker compose down`.

### 2. Abrir um emulador

No Android Studio, em **Device Manager**, crie um aparelho (por exemplo um Pixel com
Android 14 ou mais recente, imagem x86_64) e inicie-o.

### 3. Instalar o APK da release

Baixe o APK da [última release](https://github.com/raquellzz/capitular-app/releases/latest)
e instale arrastando o arquivo para a janela do emulador, ou com:

```shell
adb install capitular-emulador.apk
```

O APK da release aponta para `http://10.0.2.2:8000`, que é o endereço do computador visto
de dentro do emulador. Por isso ele funciona no emulador com o backend do passo 1, e não
num celular físico (veja abaixo).

### 4. Usar

Crie uma conta na aba **Cadastrar**, crie um grupo e registre uma leitura com foto. Para
ver o modo sem rede: abra o feed uma vez, rode `docker compose stop api` e toque em
**Atualizar**. Aparece o aviso "Você está sem conexão" com as leituras guardadas.
`docker compose start api` volta ao normal.

## Rodar a partir do código

Clone os dois repositórios lado a lado na mesma pasta (`capitular-app` e `capitular-api`).

**Pelo Android Studio:** abra a pasta `capitular-app`, escolha um emulador e clique em
**Run ▶**. Com o backend do passo 1 no ar, não precisa configurar nada.

**Por script (Linux e macOS):** o comando abaixo sobe o backend com Docker, cria um
emulador exclusivo do projeto, instala o app e o abre.

```shell
./run-android.sh            # --clean começa com o emulador zerado; --help mostra as opções
```

### Celular físico (via USB)

A API só aceita conexões da própria máquina (`127.0.0.1:8000` no `compose.yaml`), então o
IP do Wi-Fi não funciona. Com a depuração USB ligada, redirecione a porta pelo cabo e
compile o app apontando para `localhost`:

```shell
adb reverse tcp:8000 tcp:8000   # repetir sempre que reconectar o cabo
./gradlew :androidApp:installDebug -Pcapitular.apiUrl=http://localhost:8000
```

No Android Studio, o mesmo endereço pode ficar em `~/.gradle/gradle.properties`
(`capitular.apiUrl=http://localhost:8000`). Lembre de remover a linha para voltar a usar
o emulador.

### Gerar o APK

```shell
./gradlew :androidApp:assembleDebug -Pcapitular.apiUrl=http://10.0.2.2:8000
```

O arquivo sai em `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. O APK não é
versionado no repositório: ele é anexado às [releases](https://github.com/raquellzz/capitular-app/releases).

## Testes e CI

```shell
./gradlew :androidApp:testDebugUnitTest
```

São 100 testes, que rodam sem aparelho e sem rede:

- **ViewModels** (feed, check-in, grupos, auth, ranking e tema), com Turbine e dublês dos
  repositórios: a sequência de estados (carregando, sucesso, vazio e erro), o "tentar de
  novo" e os eventos.
- **Interface**, com Compose UI Test e Robolectric: estados do feed, validação do
  formulário de check-in, grupos, login, ranking, navegação e botão de tema.
- **Repositórios**, com o `MockEngine` do Ktor: conversão dos DTOs, upload da foto e
  tradução de falhas (sem conexão, resposta inválida, sessão expirada).
- **Cache e sessão**, com um DataStore real em arquivo temporário, e a **renovação do
  token**, inclusive com várias requisições ao mesmo tempo.

O GitHub Actions (`.github/workflows/ci.yml`) roda os testes e compila o APK a cada push e
pull request para a `main`. O relatório local fica em
`androidApp/build/reports/tests/testDebugUnitTest/index.html`.

## Arquitetura

O código fica em `androidApp/src/main/kotlin/br/imd/ufrn`, em camadas:

- `domain`: entidades, interfaces dos repositórios e falhas com nome
  (`FalhaNoRepositorio`). Não depende de Android, Compose, Ktor, DataStore nem Koin.
- `data`: `remoto` (Ktor, DTOs e `chamadaDeRede`, que traduz as exceções em falhas do
  domínio) e `local` (DataStore: sessão, preferências e os caches, no padrão Decorator).
- `presentation`: telas em Compose, ViewModels com `StateFlow` e `EstadoDaTela`
  (carregando, vazio, sucesso, erro), navegação e tema.
- `di`: módulos do Koin (`dadosModule`, `feedModule`, `authModule`, `temaModule`).

O diagrama das camadas, o caminho de um dado do backend até a tela e as justificativas
estão em [docs/arquitetura.md](docs/arquitetura.md).

## Navegação, deep link e acessibilidade

- Destinos tipados (`@Serializable`) com Navigation Compose. Em tela compacta, Feed,
  Ranking e Grupos ficam numa barra inferior; em tela larga, num trilho lateral.
- O registro de leitura abre por deep link. Com o app instalado e logado:

  ```shell
  adb shell am start -W -a android.intent.action.VIEW -d "capitular://check-in" br.imd.ufrn
  ```

- Títulos marcados como cabeçalho, descrições para imagens e indicadores de carregamento,
  alvos de toque de pelo menos 48 dp e cores sempre pelo tema (legíveis no claro e no
  escuro).

## Documentação e entregáveis

- [Proposta do produto](docs/proposta.md) e [quadro de tarefas](https://github.com/users/raquellzz/projects/1)
- [Arquitetura](docs/arquitetura.md) e [registro de uso de IA](docs/uso-de-ia.md)
- [Última release com o APK](https://github.com/raquellzz/capitular-app/releases/latest)
- Vídeo final (Sprint 2): **adicionar o link**
- [Vídeo de apresentação do MVP (Sprint 0)](https://drive.google.com/file/d/17V080nPkhYQYCTstLCTz57ZcQpRpJW-A/view?usp=sharing)
