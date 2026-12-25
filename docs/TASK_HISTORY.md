# FlashLang: histórico de tarefas

Cada tarefa foi enviada ao Codex como um prompt isolado, seguida de revisão do diff, build, testes, teste manual no celular e um commit. Os números são os rótulos usados nos prompts.

> Escrito a partir do histórico das conversas. Confirme o status real no `git log` e no código.

## Concluídas

| # | Tarefa | Resultado |
|---|---|---|
| 1 | Camada de dados | Room: `Deck`, `Card`, DAOs, `AppDatabase`, `DeckRepository`, testes |
| 2 | Tela inicial e navegação | Lista de baralhos, Navigation Compose, exclusão com confirmação |
| 3 | Importação por JSON | `DeckImporter`, validação, tela de importação |
| 4 | Botão "Copiar prompt" | Prompt de geração de cards na tela de importação |
| 5 | Tela de estudo | Card que vira (rotação), anterior/próximo, progresso |
| 6 | Importador tolerante | Limpeza de JSON de diferentes IAs (barras invertidas, entidades HTML, aspas curvas...) |
| 7 | Pronúncia por áudio | TextToSpeech, ícone de som, mensagem de idioma indisponível |
| 8 | Repetição espaçada | `Scheduler` (SM-2 simplificado), migração do Room, pendentes do dia |
| 9 | Exportar e importar arquivos | Exportação por compartilhamento e importação por arquivo (SAF) |
| 10 | Gerenciar cards | Lista com busca, editar, adicionar, excluir, renomear baralho |
| 11 | Ícone do app | Ícone adaptativo e monocromático a partir do desenho do autor |
| 12 | R8 | Minificação e redução de recursos no release |
| 13 a 15 | Card de baralho | Novo layout, botão Excluir, toque no card abre o estudo |
| 16, 16b, 18, 18b | Mecanismo de voz da Samsung | Tentativa e diagnóstico; descartada (serviço não exportado) |
| 17 | Voz e velocidade | Caixa "Voz" com teste, velocidade e escolha salva por idioma |
| 19 | Limpeza do TTS | Remoção do código da Samsung; vozes online marcadas |
| 20 e 21 | Menu do card | Menu de três pontos; conteúdo alinhado à esquerda |
| 22 | Campos `ipa` e `note` | Migração, importador, exportação, edição e verso do card |
| 23 | Tela de prompts | Prompts prontos, marcadores, `FORMAT_BLOCK`, copiar |
| 24 e 24b | Prompts próprios | Criar, editar, duplicar e excluir; `FlowRow` nos chips |
| 25 | Prompts extras | Terminações -s/-es, pares mínimos, sons difíceis, acento, falsos cognatos, phrasal verbs, espanhol, conversa |
| 26a | Cards de lacuna (cloze) | Campo `format`, importador, estudo, prompt de cloze |
| 26b | Modo Pronúncia | Áudio automático, ouvir devagar, mostrar palavra, preferência por baralho |
| 26c | Menu da tela de estudo | Ícones em todos os itens, modo atual visível |
| 27 | Categorias de baralhos | Campo `category` no `Deck` (nulo = sem categoria), migração, chips de filtro e seções na tela inicial, diálogo de categoria, gerenciar categorias, campo no JSON e na importação, linha de categoria no `FORMAT_BLOCK` para prompts prontos |
| 28 | Backup e restauração | Tela Backup: exportar tudo, só baralhos e só prompts (com progresso opcional), salvar em arquivo, compartilhar e restaurar com resumo e conflitos |
| 28b | Correção do compartilhamento | Erro de FileProvider ("Failed to find configured root") corrigido; função única de arquivo temporário em `cache/exports/` |
| A2 | Exportação de esquemas do Room e testes de migração | `exportSchema = true`, geração do `6.json` via KSP e testes unitários das migrações 1 a 6 (`AppDatabaseMigrationTest.kt`) |
| A3 | Leitura estrita no DeckImporter e restauração de backup | "Leitura estrita primeiro" em `DeckImporter.parse` (reparos de `cleanInput` apenas como fallback) e validação em memória no `BackupService` (`validateAndNormalize`), preservando aspas curvas e entidades HTML |
| A4 | Higienização de recursos e templates | Limpeza de duplicidade em `file_paths.xml`, remoção de cores mortas em `colors.xml`, alinhamento do tema base em `themes.xml` (`Theme.Material.NoActionBar`) e exclusão de testes de template (`ExampleUnitTest`, `ExampleInstrumentedTest`) |
| B1 | Contador de pendentes reativo ao tempo | Ticker periódico (a cada 30s) no `HomeViewModel` com `observeDecksWithCardCount(timeFlow)` via `flatMapLatest` no repositório; pausa automática com `WhileSubscribed(5_000)` e testes unitários determinísticos em `HomeViewModelTest.kt` |
| B2 | Ciclo de vida e retenção de estado Compose | Adoção de `collectAsStateWithLifecycle()` em todas as telas (`lifecycle-runtime-compose:2.9.4`), `rememberSaveable` (com `TextFieldValue.Saver`) em editores e retenção de diálogos na rotação (`rememberSaveable` com IDs primitivos em `HomeScreen` e `PromptsScreen`) |
| B3 | Prompt de importação rápida | `buildImportPrompt` com texto opcional e remoção da seção `TEXTO:` quando vazio (eliminando `(não informado)`); campo `sourceText` na `ImportScreen`; testes unitários em `ImportPromptTest.kt` |
| C1a | Identidade visual — Cores, tema XML e contraste | Implementação da paleta Opção A (Índigo e Âmbar), remoção de `dynamicColor`, temas XML claro/escuro para abertura a frio e testes WCAG (`ThemeContrastTest`) |
| C1b | Escala tipográfica completa Material 3 | Configuração dos 15 papéis tipográficos em `Type.kt` (Display, Headline, Title, Body, Label) com `FontFamily.Default`, otimizados para termos de vocabulário, transcrições IPA e frases cloze |
| C1c | Escala de formas e espaçamentos | Criação de `Shape.kt` (cantos de 4dp a 28dp) e `Spacing.kt` (tokens de 0dp a 32dp via `MaterialTheme.spacing`), integrados ao `FlashLangTheme` |
| C2b | Redesenho visual premium da tela de estudo | Cabeçalho de progresso duplo com LinearProgressIndicator; StudyCard com efeito empilhado (stacked cards), pills e divisores; grade 2x2 de botões com tons container (Errei, Difícil, Bom, Fácil); fundo unificado com a TopAppBar e áudio contextual de exemplo no verso |
| C3a | Redesign da HomeScreen (Meus baralhos) | Implementação pixel-perfect do Grupo 1 do HTML: TopBar com faísca de prompts, chips em pills, Hero banner "Para revisar hoje" com contador de 32sp, seções colapsáveis com chevron, linhas de baralho com cantos de 14dp e badges ovais (âmbar/verde), e Extended FAB (18dp) |
| C2e | Redesign de Gerenciar baralho e Editar card | Implementação pixel-perfect no Compose: ManageCardsScreen com busca em pílula (999dp), contadores de progresso, term rows com divisores, menu popup (.popup em 200dp, cantos 14dp e --surface-2) e Extended FAB (18dp); CardEditorScreen com controles segmentados (.seg) em grade de 2 colunas, inputs com cantos de 10dp e labels superiores (12sp), botões Salvar (14dp) e Excluir card (.btn-danger); criação de docs/IMPLEMENTATION_PROGRESS.md |
| C2f | Redesign das telas de Importação e Backup | Implementação pixel-perfect no Compose: ImportScreen com caixa monoespaçada 13sp (260dp), grade 2 colunas de botões tonais (Colar e Arquivo), card reativo com check verde "JSON válido" e botão largo na base; BackupScreen com hero banner 20dp, checkbox de progresso de estudo e modal customizado 24dp "Exportação pronta" (.dialog com scrim); atualização de docs/IMPLEMENTATION_PROGRESS.md |
| C2g | Hotfix de áudio e botões da StudyScreen e ajuste de IME | Áudio superior no verso restrito ao termo (`card.term`); botões de avaliação exibidos apenas com o cartão virado; simplificação dos botões de avaliação no estilo `.ans` do HTML (sem ícones, cantos de 14dp, cores semânticas da HomeScreen); e adição de `Modifier.imePadding()` em `ImportScreen` e `CardEditorScreen` para evitar sobreposição do teclado |
| C2g | Redesign do ecossistema de Prompts (Lista, Detalhe e Criação) | Implementação pixel-perfect no Compose: PromptsScreen com container tracejado (.drop) e seções categorizadas; PromptDetailScreen com seletor de idioma em cards (.lang), prévia monoespaçada (.mono) e botões de cópia/importação; UserPromptEditorScreen com marcadores em chips (.tag) injetáveis no cursor, switch de geração de baralho e tratamento obrigatório de teclado com imePadding() em ambas as telas de edição; conclusão do IMPLEMENTATION_PROGRESS.md |
| Hotfix | Título dinâmico da StudyScreen | Exibição do nome do baralho na TopAppBar da StudyScreen com TextOverflow.Ellipsis (21sp semi-bold) e carregamento reativo via StudyViewModel |
| C3b | Menu Principal do Topo (HomeScreen) | Estilização pixel-perfect do menu popup flutuante (.popup em 220dp, cantos 14dp, surfaceContainerHigh) e itens (.mi com 14sp e ícones de 18dp) na TopAppBar da HomeScreen |
| C3c | Menu Contextual de Cada Baralho (HomeScreen) | Borda de destaque primário no card ativo (outline), container popup flutuante (.popup em 200dp, cantos 14dp) e itens (.mi com 14sp, sem divisores e exclusão em vermelho) nos cards de baralho da HomeScreen |
| C3d | Bottom Sheet de Mudança de Categoria (HomeScreen) | Substituição do diálogo clássico pelo ModalBottomSheet oficial (.sheet com cantos 24dp, .grab de 36dp, lista com radio buttons customizados de 20dp, expansão de nova categoria e botão Salvar primário de 14dp) |
| C3e | Diálogo de Confirmação de Exclusão (HomeScreen) | Modal centralizado oficial (.dialog com cantos de 24dp, .scrim escurecido, título 19sp, descrição detalhada com contagem de cards e botão de ação perigosa em --red-bg e --red) |
| C2h | Modo Estudo Pronúncia - Frente do Card (StudyScreen) | Variação oficial da frente do card no modo pronúncia (badge Pronúncia, botão redondo de áudio 96x96dp, pílulas .pill de ouvir de novo, ouvir devagar e mostrar palavra, e dica .hint com ícone de microfone) |
| C2i | Bottom Sheet de Opções do Estudo (StudyScreen) | Substituição do DropdownMenu pelo ModalBottomSheet oficial (.sheet de cantos 24dp, .grab de 36dp, rótulo de voz à direita, modo de estudo com chevron e reprodução automática com Switch e opacidade condicional) |
| C2j | Bottom Sheet de Seleção do Modo de Estudo (StudyScreen) | Substituição do diálogo clássico pelo ModalBottomSheet oficial (.sheet de cantos 24dp, .grab de 36dp, opções Padrão, Invertido e Pronúncia com descrições e radio buttons customizados de 20dp) |
| C2k | Bottom Sheet de Escolha de Voz TTS (StudyScreen) | Substituição do diálogo clássico pelo ModalBottomSheet oficial (.sheet de cantos 24dp, .grab de 36dp, lista de vozes com radio buttons customizados de 20dp, ação Testar à direita, expansão + X vozes e botão Fechar tonal de 14dp) |
| C3f | Navegação por Deslize Horizontal nas Categorias (HomeScreen) | Integração do HorizontalPager sincronizado bidirecionalmente com os chips de categoria, suporte dinâmico a novas categorias e HeroBanner contextual por aba |
| C4a | Tela de Estatísticas (StatsScreen) e Navegação | Implementação da StatsScreen inspirada no design Onyx dark (vidro translúcido .ox-glass, bordas finas .ox-rim e cantos de 18dp), HeroBanner clicável na HomeScreen com navegação integrada, grade 2x2 de métricas principais (revisados hoje, sequência, retenção e dominados), gráfico de barras semanal com coluna de hoje iluminada, distribuição do aprendizado (novos, em aprendizado e dominados), seletor de período e rastreamento local com StudyStatsTracker |
| C4b | Barra de Avaliação SRS em Linha Única (StudyRatingButtons) | Conversão da grade 2x2 para linha única horizontal de 4 colunas com peso uniforme (weight 1f), cantos de 16dp, rótulo "De novo", micro-ícones inline de 12dp (Timer, Schedule, Update, Verified) e preservação estrita das cores de tema do projeto |
| C4c | Passos Intraday e Intervalos Iniciais do SRS (Scheduler) | Atualização das regras do SRS para a fase inicial (De novo: 2 min, Difícil: 10 min, Bom: 15 min, Fácil: 4 d), formatação com espaçamento nos subtítulos dos botões de avaliação e testes unitários correspondentes |
| C4e | Refatoração Visual do StudyCard (Altura Unificada, Foco Zen e Exemplo em Destaque) | Estabilização da altura com heightIn(min = 440.dp) e botão Mostrar resposta para eliminar saltos no flip, frente Foco Zen (34sp bold, waveform de áudio e dica ancorada) e container destacado para o exemplo contextual no verso |
| C4f | Containers de Destaque para Instruções e Dicas no StudyCard | Encapsulamento das instruções de toque/pronúncia do rodapé da frente e do campo note do verso em Surface dedicado (.sheet/.pill sutil com cantos 12dp, fundo surfaceContainer e borda fina de 1dp), padronizando a hierarquia visual em todos os modos de estudo |
| C4g | Design System Preto/Branco/Laranja e Redesign da HomeScreen | Implementação da paleta Onyx/Fogo (Preto profundo #0B0B0C, Grafite #141416, Laranja neon #FF7A00 e Laranja queimado WCAG AA #C84800); e redesign da HomeScreen fiel ao protótipo HTML v3 (TopBar large 32sp, chips em pílula 999dp, Hero card com gradiente radial e chevron para StatsScreen, seções com chevron animado, cards com ícone de livro 14dp e badges semânticas, e FAB pílula) |
| C4h | Correção de Contraste e Suporte ao Modo Claro na StatsScreen | Eliminação de cores escuras hardcoded (OnyxGlassColor/OnyxSlotColor), adoção de tokens semânticos M3 (surfaceContainer, surfaceContainerHighest, onSurface e onSurfaceVariant) em todos os cards, chips e gráficos, garantindo contraste WCAG AA no modo claro e preservando o visual Onyx no modo escuro |
| C4i | HomeScreen: Chips Monocromáticos e Tipografia Archivo | Estilização invertida no chip ativo (.chip.on: branco sobre preto no tema escuro, grafite sobre branco no claro), integração da Google Font Archivo (pesos Bold 700 e ExtraBold 800) via ui-text-google-fonts com fallback offline e aplicação no título da TopBar ("Meus baralhos"), contador do HeroBanner e cabeçalhos de seção |
| C4j | Barra Inferior Flutuante (FloatingBottomDock) e Estrutura de Abas | Implementação da barra de navegação flutuante translúcida (.dock em 70dp com cantos 36dp) com 3 abas principais (Baralhos, Prompts e Backup), visibilidade animada apenas nas rotas de nível superior, limpeza de botões redundantes na HomeScreen, elevação dos FABs em 96dp e respiro inferior de rolagem em 120dp |
| C4k | FloatingBottomDock: Superfície Densa e Scrim Fade na Base | Calibração da opacidade do Dock para 95%~96% (#F2141416 no escuro / #F5FFFFFF no claro) com contorno .ox-rim e adição de gradiente suave de 110dp (scrim fade) na base da HomeScreen sem bloquear eventos de toque |
| C4l | Glassmorphism com Haze, Preferências e Configurações | Integração da biblioteca Haze (1.3.1) para backdrop blur em tempo real no FloatingBottomDock, persistência reativa com AppSettingsPreferences (ativo por padrão no Android 12+), diálogo de configurações no menu ⋮ da HomeScreen com switch M3 e alternância suave entre o modo blur e superfície densa |
| C4m | HomeScreen: Preenchimento Inferior do LazyColumn (190dp) | Aumento do contentPadding inferior do LazyColumn para 190dp (folga livre de 38dp acima do Extended FAB), unificação dos recuos laterais de 16dp e garantia de toque desobstruído no menu ⋮ do último baralho |
| C4n | HeroBanner: Implementação da Opção 1 (Hero Glow) | Destaque do cartão de revisões com gradiente radial no canto superior direito, borda iluminada em laranja neon (escuro) e pêssego aquecido (claro), tag em caixa alta e contador em 34sp Archivo ExtraBold |
| C4o | FloatingBottomDock: Escurecimento do Container para Preto Profundo | Calibração do fundo no tema escuro para preto Onyx profundo (0xD908080A com blur e 0xF808080A no fallback), refinamento do contraste da pílula da aba ativa (0x33FAF7F6) e preservação do modo claro |
| C4p | HazeState Compartilhado, Cards de Prompts e Dock em Cápsula | Extensão do backdrop blur (Haze) para PromptsScreen e BackupScreen com contentPadding de 195dp, redesign dos cards de prompts alinhados ao padrão HomeDeckRow (bloco 44x44dp com AutoAwesome) e indicador em cápsula unificada (ícone + texto) no FloatingBottomDock |
| C4q | Redesign de Configurações e Unificação de FABs em Pílula (999dp) | Reconstrução do SettingsDialog (.dialog com cantos 28dp, ícone BlurOn 38x38dp e botão Concluído em pílula) e padronização de todos os Extended FABs do app (Importar, Criar prompt e Estudar) em RoundedCornerShape(999.dp) |
| C4r | Estilização Visual de Lacunas (Cloze) e Redesign de Categorias | Composable ClozeSentenceText com InlineTextContent, bloco azul petróleo #164E63 com sublinhado neon ciano #38BDF8 e largura proporcional estável (zero layout shift); correção do bug de categoria vazia e redesign do CategoryManagerDialog (.dialog com cantos de 28dp, ícones de pasta 36x36dp e botão Concluído em pílula 999dp) |
| C4t | Linha de Pronúncia Interativa com TTS e Bloqueio de Flip | Composable StudyCardPronunciationRow unificado com clip(12dp), ripple e Role.Button no verso dos cards de estudo (padrão e cloze), disparando áudio TTS e consumindo o clique para evitar a virada acidental do cartão |
| C4v | Redesign da ImportScreen no Padrão Onyx | Modernização visual da tela de importação: container Surface de 20dp para editor JSON monospace, botões rápidos Colar/Arquivo e botão Importar em pílulas totais (999dp), campo de categoria com ícone Folder e cantos de 16dp, card de validação e diálogo de duplicatas alinhados ao padrão Onyx |
| c4w | Limpeza de warnings de deprecation | Migração de `hazeChild` → `hazeEffect` (`FloatingBottomDock`), `LocalClipboardManager` → `LocalClipboard` (`ImportScreen`, `PromptsScreen`) e `Locale("es", "ES")` → `Locale.forLanguageTag("es-ES")` (`StudyScreen`), zerando os warnings de `compileDebugKotlin` |
| c4x | Seletor de vozes TTS com categorias Offline/Online | Remoção da caixa de destaque do item selecionado (mantendo apenas o radio button), separação condicional em "Vozes offline" e "Vozes online" com divisores só entre itens da mesma seção, remoção do sufixo "(online)" redundante na lista e manutenção no resumo do `StudyOptionsBottomSheet` |
| c4y | Recorte do ripple no cartão de estudo | Migração de `Card` em `StudyCard` para a sobrecarga nativa `Card(onClick = ..., shape = RoundedCornerShape(24.dp))` e adição de `.clip(RoundedCornerShape(12.dp))` antes do `.clickable` no termo do verso em `StudyScreen.kt` |
| c4w | Modo de estudo Invertido | Conexão de `StudyMode.INVERTED` (persistido em `DeckStudyPreferences`) ao `StudyCard`: frente de cards básicos exibe apenas a tradução + badge "Invertido" (sem termo, IPA, botão de áudio nem autoplay); verso destaca o termo com tradução secundária; cards cloze e SM-2 inalterados; testes em `StudyPreferencesTest.kt` |
| c4z | Desabilitar modo Invertido em cards cloze | Desabilitação visual e de clique da opção "Invertido" no `StudyModeBottomSheet` (`alpha(0.38f)`, desmarcada, subtítulo "Indisponível para cartões de lacuna") e subtítulo "Invertido (indisponível para lacuna)" no `StudyOptionsBottomSheet` em cards `cloze`, sem sobrescrever `DeckStudyPreferences`; teste em `StudyPreferencesTest.kt` |
| c5a | Desabilitar Invertido e Pronúncia em cards cloze | Generalização para `isStudyModeAvailable` e `isStudyModeOptionSelected` em `StudyPreferences.kt`, desabilitando ambos os modos (e o autoplay) em cards `cloze` no `StudyModeBottomSheet`/`StudyOptionsBottomSheet` sem alterar `DeckStudyPreferences`; testes atualizados em `StudyPreferencesTest.kt` |
| C5b | Exploração visual Onyx OLED no Stitch (Fase 1) | Atualização de `.stitch/DESIGN.md` para OLED puro (`#000000`), bordas hairline e laranja Onyx (`#FF7A00`) sem paleta arco-íris; geração de 3 variações de `Meus baralhos` e 3 de `Estatísticas` no Stitch (`projects/3604846990968092175`), com aprovação de *Hairline Architectural* e *Swiss Hairline Telemetry* |
| C5c | Implementação Onyx OLED em Home e Stats (Fase 2) | Novos tokens `OnyxColors` (`Color.kt`/`Theme.kt`/`colors.xml`), componentes compartilhados (`OnyxComponents.kt`), alinhamento do `FloatingBottomDock`, projeção real `clozeCount` (`DeckListItem`/`DeckDao`), redesign de `HomeScreen` (*Hairline Architectural*) e `StatsScreen` (*Swiss Hairline Telemetry*) com chips harmonizados (`#FAF7F6`/`#000000`), gráfico mensal responsivo (`getMonthlyDailyReviews`), correção do bug `0 (1%)` via maiores restos (`computeDistributionPercentages`) e novos testes unitários (`HomeViewModelTest`, `StatsViewModelTest`, `StudyStatsTrackerTest`, `ThemeContrastTest`) |
| C5d | Exploração visual Onyx OLED de Prompts e Backup no Stitch (Fase 1) | Sincronização de `.stitch/DESIGN.md` no projeto `3604846990968092175` e geração de 2 variações de `Prompts` e 2 de `Backup` (incluindo seção `Google Drive`), aprovando *Grouped Hairline Ledger* (`node_16090209540874081069`) e *Compact Swiss Ledger* (`node_16269746688510454830`) |
| C5e | Implementação Onyx OLED em Prompts e Backup (Fase 2) | Extensão de `OnyxComponents.kt` (`clip(shape)` interno + `OnyxSectionEyebrow`, `OnyxPrimaryPillButton`, `OnyxHairlinePillButton`), redesign de `PromptsScreen` (*Grouped Hairline Ledger* + `isClozePrompt`), modelo `GoogleDriveBackupState` honesto (`ComingSoon`) e regra de CTA único `isLocalExportPrimaryCta` em `BackupViewModel.kt`, redesign de `BackupScreen` (*Compact Swiss Ledger* com `FlowRow` responsivo e sem dependências de Drive/OAuth), e testes em `PromptsHelpersTest.kt` e `BackupUiStateTest.kt` |
| C5f | Categoria `Fluência`, prompts de Collocations/Chunks e ajuste em Phrasal verbs | Adição de `cardFormat`/`isCloze` em `PromptTemplate` e `isClozePromptBody` em `PromptBuilder.kt`; `PromptsScreen` passa a usar `template.isCloze`; nova categoria `Fluência` entre `Vocabulário` e `Pronúncia` com `collocations-in-context` (`cloze`) e `chunks-and-expressions` (`basic`) em entrada híbrida texto/tema; refinamento de `phrasal-verbs-and-collocations` (título `"Phrasal verbs do texto"`, mantendo ID); testes em `PromptBuilderTest.kt` e `PromptsHelpersTest.kt` |


Documentação: `README.md` atualizado até a Tarefa 26 (não menciona ainda o Backup).


## Ideias futuras

- Gravar a própria voz e comparar com a do app
- Reconhecimento de fala para conferir a pronúncia
- Estatísticas de progresso e sequência de estudo
- Lembretes diários de revisão
- Filtros de cards por tipo dentro do baralho (palavras, expressões, lacuna)

## Pendências antes da versão 1.0

- Revisão final das telas no celular (fonte normal e maior)
- Backup dos baralhos e dos prompts próprios
- APK release assinado, testado no aparelho
