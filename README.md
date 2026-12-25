<div align="center">

# FlashLang

**App Android *offline-first* de flashcards para inglês e espanhol com repetição espaçada SM-2, síntese de voz (TTS), prompts para IA e backup opcional no Google Drive.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-API%2026%E2%80%9337%20(8.0%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/crisgdo/FlashLang/releases)
[![Releases](https://img.shields.io/badge/Download-APK%20Release-FF7A00?style=flat-square&logo=github&logoColor=white)](https://github.com/crisgdo/FlashLang/releases)

[Capturas de tela](#capturas-de-tela) • [Como usar](#como-usar-prompts--ia--importar--estudar) • [Cards Cloze e JSON](#cards-básicos-vs-cards-cloze) • [Backup e Google Drive](#backup-google-drive-e-privacidade) • [Instalação](#instalação-e-como-executar)

</div>

---

O **FlashLang** transforma textos reais, músicas, diálogos ou temas de estudo em baralhos de revisão com poucos toques. Todos os dados ficam salvos **localmente no dispositivo** (sem servidor próprio, sem anúncios e sem rastreamento), com traduções e interface em português do Brasil (`pt-BR`) e conteúdo de estudo em **inglês (`en-US`)** e **espanhol (`es-ES`)**.

## Capturas de tela

<table align="center">
  <tr>
    <td align="center">
      <img src="docs/screenshots/home.png" alt="Meus baralhos" width="230" /><br />
      <sub><strong>Meus baralhos</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/study.png" alt="Tela de estudo" width="230" /><br />
      <sub><strong>Tela de estudo</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/stats.png" alt="Estatísticas" width="230" /><br />
      <sub><strong>Estatísticas</strong></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/prompts.png" alt="Prompts" width="230" /><br />
      <sub><strong>Prompts</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/text.png" alt="Gerador de prompt (Cloze)" width="230" /><br />
      <sub><strong>Gerador de prompt (Cloze)</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/backup.png" alt="Backup e Google Drive" width="230" /><br />
      <sub><strong>Backup e Google Drive</strong></sub>
    </td>
  </tr>
</table>

## Interface (Onyx UI)

O app adota a linguagem visual **Onyx OLED** — projetada para leitura prolongada com alto contraste e mínimo ruído visual:

- **Canvas OLED preto puro (`#000000`)** com superfícies flutuantes em Obsidian (`#0A0A0C`) e contornos finos *hairline* (`1dp`, `#222226` / `#1D1D21`) no lugar de blocos cinza preenchidos.
- **Laranja Onyx (`#FF7A00`)** como único acento de destaque para CTAs primários, progresso, pendências e estados ativos; suporte preservado para **tema claro**.
- **Tipografia editorial** combinando **Archivo** (títulos e contadores) com `tabular-nums` para alinhamento limpo de métricas.
- **Navegação em cápsula (`FloatingBottomDock`)** entre **Baralhos**, **Prompts** e **Backup**, com **efeito de vidro** opcional (via Haze, configurável no menu da Home).
- **Overlays padronizados:** diálogos no estilo *Precision Architectural* (sem caixas aninhadas, divisórias *full-bleed* e `Cancelar` sempre neutro), bottom sheets flutuantes ergonômicos e `Snackbar` posicionado acima do dock.
- **Ícones `Outlined`** e áreas de toque mínimas de `48dp` em todo o app.

---

## Como usar (Prompts → IA → Importar → Estudar)

1. **Escolher e copiar o prompt**
   - Abra a aba **Prompts** e selecione um dos prompts prontos (Vocabulário, Fluência, Pronúncia ou Conversa) — ou crie um prompt próprio.
   - Preencha apenas os campos pedidos (`{{IDIOMA}}`, `{{TEXTO}}`, `{{LISTA}}` ou `{{FOCO}}`) e toque em **Copiar prompt**.
   - Em prompts que geram baralho, o app anexa automaticamente o bloco de formato JSON ao final para evitar erros de importação.

2. **Gerar os cards com qualquer IA**
   - Cole o prompt copiado no **Gemini**, **ChatGPT**, **Claude** ou outra IA de sua preferência junto com um texto, música, diálogo, lista de palavras ou tema.
   - Copie o JSON retornado pela IA (mesmo que venha cercado por markdown ou texto extra).

3. **Importar no FlashLang**
   - Na aba **Baralhos**, toque em **+ Importar**.
   - Cole o JSON ou carregue um arquivo `.json`.
   - Escolha uma **categoria** existente ou informe uma nova e toque em **Importar baralho**.
   - Se já existir um baralho com o mesmo nome, o app pergunta se você deseja **Manter os dois** (com sufixo) ou **Substituir existente**.

4. **Estudar e acompanhar o progresso**
   - Toque no baralho para revisar os cards pendentes do dia (ou use **Estudar tudo mesmo assim** sem alterar o agendamento).
   - Acompanhe retenção, sequência, atividade semanal/mensal e distribuição do aprendizado na tela de **Estatísticas**.

> **Importador tolerante:** o `DeckImporter` tenta primeiro leitura estrita e, se necessário, limpa cercas markdown (` ```json `), texto antes/depois do objeto JSON, aspas curvas, espaços invisíveis, entidades HTML, barras invertidas antes de quebra de linha e vírgulas finais. Também normaliza `language` (`"English"`, `"inglês"` → `en`; `"spanish"`, `"español"` → `es`), `type` (`"phrase"`, `"idiom"`, `"expressão"` → `expression`; `"palavra"` → `word`), `format` (`"lacuna"` → `cloze`) e lacunas variadas (`____`, `[...]`, `…` → `___`).

### Prompts prontos

Organizados em grupos no estilo *Grouped Hairline Ledger* na aba **Prompts**:

| Prompt | Categoria | Formato | Para que serve |
|---|---|---|---|
| Vocabulário de textos que li | Vocabulário | Básico | Palavras e expressões úteis de um texto, com tradução, IPA e frase nova |
| Falsos cognatos | Vocabulário | Básico | Palavras parecidas com o português, mas com outro significado |
| Phrasal verbs do texto | Vocabulário | Básico | Extrai phrasal verbs úteis que aparecem em um texto |
| Cloze: frases com lacuna | Vocabulário | `CLOZE` | Frases contextualizadas com uma lacuna `___` para completar |
| Collocations em contexto | Fluência | `CLOZE` | Combinações naturais de palavras (entrada por texto ou tema) com alerta de tradução literal |
| Chunks e expressões prontas | Fluência | Básico | Blocos naturais reutilizáveis (3+ palavras) com padrão encaixável e registro |
| Pronúncia dos verbos terminados em -ed | Pronúncia | Básico | Passado regular: `/t/`, `/d/` ou `/ɪd/`, com a regra |
| Sons das vogais: curto e longo | Pronúncia | Básico | Vogais curtas e longas, *magic e*, vogais dobradas e exceções |
| Terminações -s e -es | Pronúncia | Básico | `/s/`, `/z/` ou `/ɪz/` em plurais e 3ª pessoa, com a regra |
| Pares mínimos | Pronúncia | Básico | Contrastes de sons próximos (ex.: *ship* / *sheep*) |
| Sons difíceis do inglês para brasileiros | Pronúncia | Básico | `th`, `r` final, `/æ/`, `h` aspirado, consoantes finais e `-ing` |
| Acento da palavra | Pronúncia | Básico | Sílaba tônica e contrastes substantivo/verbo |
| Sons do espanhol | Pronúncia | Básico | `b/v`, `r/rr`, `j/g`, `ll/y`, `ñ`, ditongos e regras de acentuação (*tilde*) |
| Conversa sobre o texto | Conversa | Texto | Diálogo com correções explicadas em português (não gera baralho) |

Prompts próprios podem ser criados, editados, duplicados e excluídos. Um interruptor define se o prompt gera baralho (anexando o bloco de formato JSON) ou serve apenas para cópia de texto.

---

## Cards Básicos vs. Cards Cloze

- **Cards básicos (`"format": "basic"` ou omitido):** exibem o termo na frente (ou a tradução no modo *Invertido*) e revelam tradução, pronúncia (IPA), nota gramatical/fonética e frase de exemplo no verso.
- **Cards de lacuna (`"format": "cloze"`):** o campo `example` traz a frase com `___` no lugar da resposta, e `term` deve ser **exatamente a palavra ou expressão que preenche a lacuna** (na forma flexionada usada na frase). Na revisão, a frente exibe a frase com `___` e a tradução como dica; o verso destaca a resposta na frase completa e libera o áudio.

### Exemplo de JSON válido

Este exemplo segue exatamente o schema aceito pelo importador do FlashLang (`deckName`, `language`, `category` opcional, um card básico e um card `cloze`):

```json
{
  "deckName": "Inglês no trabalho",
  "language": "en",
  "category": "Fluência",
  "cards": [
    {
      "term": "walked",
      "type": "word",
      "format": "basic",
      "termTranslation": "andou, caminhou",
      "example": "She walked to the office yesterday.",
      "exampleTranslation": "Ela caminhou até o escritório ontem.",
      "ipa": "/wɔːkt/",
      "note": "Termina em /t/: o som anterior (/k/) é surdo."
    },
    {
      "term": "make",
      "type": "word",
      "format": "cloze",
      "termTranslation": "tomar (uma decisão)",
      "example": "We need to ___ a decision before Friday.",
      "exampleTranslation": "Precisamos tomar uma decisão antes de sexta-feira.",
      "ipa": "/meɪk/",
      "note": "Collocation: make a decision (neutro). Evite traduzir literalmente como 'do a decision'."
    }
  ]
}
```

| Campo | Valores | Obrigatório | Descrição |
|---|---|---|---|
| `deckName` | texto | sim | Nome do baralho |
| `language` | `en` ou `es` | sim | Idioma de estudo |
| `category` | texto | não | Categoria para agrupar o baralho na Home |
| `cards[].term` | texto | sim | Palavra, expressão ou resposta exata da lacuna (`cloze`) |
| `cards[].type` | `word` ou `expression` | sim | Tipo do termo |
| `cards[].format` | `basic` ou `cloze` | não | Formato do card; padrão `basic` (aceita `lacuna`) |
| `cards[].termTranslation` | texto | sim | Tradução em português do Brasil |
| `cards[].example` | texto | sim | Frase de exemplo (com `___` nos cards `cloze`) |
| `cards[].exampleTranslation` | texto | sim | Tradução completa da frase |
| `cards[].ipa` | texto | não | Pronúncia em IPA (aceita `pronunciation` e `phonetic`) |
| `cards[].note` | texto | não | Regra, registro ou dica em português (aceita `rule` e `notes`) |

---

## Modos de estudo, vozes e repetição espaçada

Pelo menu **Opções de estudo** (canto superior direito da tela de estudo), você acessa:

- **Editar card:** abre o editor direto para o card atual.
- **Modo de estudo** (salvo por baralho):
  - **Frente → Verso (Padrão):** termo na frente; tradução, IPA, nota e exemplo no verso.
  - **Verso → Frente (Invertido):** tradução na frente para treinar tradução reversa.
  - **Pronúncia:** áudio automático com a palavra oculta, botões para ouvir de novo, ouvir devagar (`0,6×` da velocidade) e mostrar a palavra antes de virar.
  - *Nota sobre cards `cloze`:* durante a revisão de um card de lacuna, os modos **Invertido** e **Pronúncia** ficam temporariamente desabilitados (sem apagar a preferência salva do baralho) para preservar a dinâmica de completar a frase.
- **Voz e pronúncia:** seleciona entre as vozes do mecanismo nativo do Android, organizadas em duas seções independentes — **VOZES OFFLINE** e **VOZES ONLINE** — exibindo idioma/região, identificador técnico e qualidade real, com botão de alto-falante para testar cada voz.
- **Embaralhar cards:** embaralha apenas a fila **restante** da sessão atual (preservando o card ativo na tela, sem alterar dados do Room nem o agendamento SM-2). Ao desativar, restaura a ordem padrão da fila restante.

### Repetição espaçada (SM-2) e Estatísticas

Após virar o card, o algoritmo **SM-2** calcula o próximo vencimento (`easeFactor`, `intervalDays`, `repetitions`, `dueAt`):

| Avaliação | Efeito |
|---|---|
| **Errei** | Zera progresso, o card volta em 10 minutos e o fator de facilidade diminui |
| **Difícil** | Intervalo cresce pouco e o fator de facilidade diminui |
| **Bom** | 1º acerto: 1 dia; 2º: 3 dias; depois multiplica pelo fator de facilidade |
| **Fácil** | Intervalo maior que "Bom" e aumento do fator de facilidade |

Na tela de **Estatísticas** (acessível pelo menu da Home), o app exibe **Retenção (%)**, **Revisados hoje**, **Sequência (dias)**, **Total dominados (≥ 21d)**, gráfico de atividade (**Esta semana** / **Este mês**) e **Distribuição do aprendizado** (*Novos*, *Em aprendizado* e *Dominados*).

---

## Backup, Google Drive e Privacidade

- **Backup local (JSON):** na aba **Backup**, você pode exportar **tudo**, **só baralhos** ou **só prompts próprios**, escolhendo se deseja **Incluir progresso de estudo** (intervalos SRS). Os arquivos podem ser salvos (Storage Access Framework) ou compartilhados (`FileProvider`). A restauração mostra prévia com contagem e opções para conflitos: **Manter os dois**, **Pular conflitos** ou **Substituir existentes**.
- **Backup na nuvem (Google Drive — opcional):** ao conectar sua conta Google, o FlashLang cria e atualiza um único arquivo visível em **`Meu Drive / FlashLang/flashlang-backup.json`** (preservando o histórico nativo de versões do Drive). O app solicita **apenas** o escopo restrito `https://www.googleapis.com/auth/drive.file`, sem ler, listar ou alterar outros arquivos da sua conta. Você pode desconectar ou revogar o acesso a qualquer momento.
- **Privacidade:** leia a [Política de Privacidade (`PRIVACY.md`)](PRIVACY.md) completa.

---

## Instalação e como executar

### Opção 1 — Instalar pelo APK pronto (Recomendado)

Baixe o `.apk` mais recente na aba **[Releases do GitHub](https://github.com/crisgdo/FlashLang/releases)** e instale no aparelho (Android 8.0 / API 26 ou superior). Na versão publicada oficialmente, o **backup no Google Drive funciona diretamente** após autorizar sua conta.

### Opção 2 — Clonar e compilar localmente (`git clone`)

**Requisitos:**
- Android Studio recente
- JDK **11** ou superior
- Android SDK com API **37** (`compileSdk` / `targetSdk = 37`, `minSdk = 26`)

```bash
git clone https://github.com/crisgdo/FlashLang.git
cd FlashLang
```

**Windows (PowerShell):**
```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

**Linux / macOS:**
```bash
./gradlew assembleDebug
./gradlew test
```

> **Nota importante sobre o Google Drive em builds locais:** ao compilar a partir do código-fonte, **100% do app e do backup local (JSON) funcionam imediatamente**. Como arquivos de assinatura (`keystore.properties`, `*.jks`, `*.keystore`, `*.p12`) não são versionados no repositório, para testar o login do **Google Drive** em uma build própria você precisará:
> 1. Criar um projeto gratuito no **Google Cloud Console** e ativar a **Google Drive API**.
> 2. Configurar a tela de consentimento OAuth com o escopo `https://www.googleapis.com/auth/drive.file`.
> 3. Criar um **Cliente OAuth para Android** com o pacote `com.cristiano.flashlang` e o **SHA-1** da sua `debug.keystore` (ou da sua keystore de release).

**Build de release assinado (opcional):** o `app/build.gradle.kts` carrega `keystore.properties` na raiz de forma **condicional** (se o arquivo não existir, o Gradle continua sincronizando e compilando normalmente). Com `keystore.properties` configurado localmente, `.\gradlew.bat assembleRelease` gera o APK minificado e assinado com R8 (`isMinifyEnabled = true`, `isShrinkResources = true`).

---

## Stack técnica

| Camada | Tecnologias (alinhadas ao `libs.versions.toml`) |
|---|---|
| Linguagem & UI | **Kotlin 2.2.10**, **Jetpack Compose** (BOM `2026.02.01`), **Material 3**, **Material Icons Extended (Outlined)**, **Google Fonts (Archivo)**, **Haze 1.3.1** |
| Arquitetura | **MVVM** (`ViewModel` + `StateFlow`), **Navigation Compose 2.9.6** |
| Banco local | **Room 2.8.4** com **KSP 2.3.6** e migrações explícitas preservando dados (`MIGRATION_1_2` a `MIGRATION_5_6`) |
| Serialização | **kotlinx.serialization JSON 1.9.0** |
| Áudio | **Android `TextToSpeech`** nativo |
| Nuvem (opcional) | **Google Drive REST API v3** via **OkHttp 4.12.0** + **OAuth (`play-services-auth 21.5.0` — `Identity.getAuthorizationClient()`)** |
| Qualidade & Build | **JUnit 4.13.2**, **AGP 9.5.3**, **R8** com regras cirúrgicas em `app/proguard-rules.pro` |

### Estrutura do projeto

```text
app/src/main/java/com/cristiano/flashlang/
├── data/
│   ├── backup/         # exportação/restauração JSON + subpacote drive/ (REST API v3 e OAuth)
│   ├── exporter/       # exportação e compartilhamento de baralhos (FileProvider)
│   ├── importer/       # DeckImporter, ClozeText e modelos ImportDeckJson
│   ├── local/          # AppDatabase, DAOs e migrações Room
│   ├── model/          # Deck, Card, UserPrompt e projeções
│   ├── preferences/    # preferências leves (tema de vidro/Haze)
│   ├── prompts/        # PromptTemplates (14 prompts prontos) e construtor com FORMAT_BLOCK
│   ├── repository/     # DeckRepository e UserPromptRepository
│   ├── scheduler/      # função pura Scheduler (SM-2)
│   └── stats/          # StudyStatsTracker
└── ui/
    ├── backup/         # Compact Swiss Ledger + integração Google Drive
    ├── components/     # FloatingBottomDock, OnyxComponents e OnyxOverlays
    ├── home/           # Meus baralhos (Hairline Architectural) e categorias
    ├── importdeck/     # importação JSON tolerante e resolução de conflitos
    ├── manage/         # gerenciamento e edição de cards/baralhos
    ├── navigation/     # FlashLangNavHost e OnyxSnackbarHost global
    ├── prompts/        # Grouped Hairline Ledger (prontos e próprios)
    ├── settings/       # SettingsDialog (efeito de vidro)
    ├── stats/          # Swiss Hairline Telemetry
    └── study/          # estudo, flip, SM-2, áudio TTS e bottom sheets
```

---

## Limitações conhecidas

- **Qualidade do conteúdo gerado por IA:** o IPA e as regras vêm da IA e podem conter imprecisões em palavras menos comuns; confira em dicionários (Cambridge, Oxford) e ajuste pelo editor de cards quando necessário.
- **Voz da Samsung:** o mecanismo TTS da Samsung não é exportado para apps de terceiros nos aparelhos testados; o app utiliza o mecanismo padrão do sistema.
- **Vozes online:** exigem conexão com a internet; as vozes offline funcionam normalmente sem rede.

## Próximos passos / ideias futuras

- Gravar a própria voz e compará-la com o áudio do app.
- Reconhecimento de fala para treinar pronúncia.
- Lembretes diários de revisão.
- Filtros de cards por tipo dentro do baralho (palavras, expressões, lacuna).

## Desenvolvimento e documentação

O projeto é desenvolvido de forma incremental seguindo as diretrizes em [`AGENTS.md`](AGENTS.md) — uma tarefa por vez, preservação de dados e testes unitários a cada etapa.

## Licença

Projeto pessoal de estudo sem arquivo de licença definido até o momento. Defina uma licença (por exemplo, MIT) antes de autorizar redistribuição ou reuso do código por terceiros.
