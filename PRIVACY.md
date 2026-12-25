# Política de Privacidade — FlashLang

**Última atualização:** 25 de dezembro de 2026

O **FlashLang** é um aplicativo Android de flashcards com foco em privacidade e funcionamento *offline-first*, desenvolvido por Cristiano de Oliveira. Esta política explica como o aplicativo trata os seus dados.

---

## 1. Dados armazenados localmente

Todos os dados criados ou importados no FlashLang — incluindo baralhos, flashcards, histórico e intervalos de revisão (algoritmo SM-2), prompts personalizados e preferências do aplicativo — são armazenados **exclusivamente no banco de dados local do seu dispositivo**.

O FlashLang não possui servidores próprios, não exibe anúncios e não utiliza ferramentas de rastreamento, telemetria ou análise de terceiros.

---

## 2. Backup opcional no Google Drive

A conexão com o Google Drive é totalmente opcional e só ocorre quando você decide conectar sua conta na tela de **Backup**.

### Escopo solicitado
O aplicativo solicita apenas o escopo não confidencial:
- `https://www.googleapis.com/auth/drive.file`

### O que o aplicativo acessa
- **Pasta e arquivo próprios:** o FlashLang cria e acessa exclusivamente a pasta `Meu Drive / FlashLang` e o arquivo de backup `flashlang-backup.json` gerado pelo próprio aplicativo. Ele **não** visualiza, lê, altera ou exclui quaisquer outros arquivos do seu Google Drive.
- **Endereço de e-mail da conta:** consultado via API do Google Drive apenas para exibir qual conta está conectada na tela de Backup. Essa informação fica salva somente no dispositivo.

### Uso e transferência de dados do Google (Limited Use)
O uso e a transferência pelo FlashLang de informações recebidas das APIs do Google aderem à [Política de Dados do Usuário dos Serviços de API do Google](https://developers.google.com/terms/api-services-user-data-policy), incluindo os requisitos de **Uso Limitado (Limited Use)**.

> *FlashLang's use and transfer of information received from Google APIs to any other app will adhere to the [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), including the Limited Use requirements.*

---

## 3. Síntese de voz (Text-to-Speech)

Os recursos de pronúncia utilizam o mecanismo nativo de síntese de voz (TTS) do Android instalado no seu dispositivo. A escolha entre vozes offline ou online depende apenas da voz selecionada por você no sistema.

---

## 4. Compartilhamento de dados

O FlashLang **não** vende, aluga, compartilha ou envia seus dados para o desenvolvedor ou para terceiros. Os backups na nuvem trafegam diretamente entre o seu dispositivo e a sua própria conta do Google Drive via conexão criptografada (HTTPS).

---

## 5. Controle, revogação e exclusão de dados

Você tem controle total sobre os seus dados a qualquer momento:
- **Desconectar no app:** toque em **Desconectar** na tela de Backup para encerrar a sessão e limpar os metadados locais da conta.
- **Revogar permissão no Google:** remova o acesso do FlashLang em [myaccount.google.com/permissions](https://myaccount.google.com/permissions).
- **Excluir backup na nuvem:** apague a pasta `FlashLang` ou o arquivo `flashlang-backup.json` diretamente no seu Google Drive.
- **Excluir dados locais:** limpe os dados do aplicativo nas configurações do Android ou desinstale o FlashLang.

---

## 6. Contato

Em caso de dúvidas sobre esta Política de Privacidade, entre em contato pelo e-mail **oliveiraj.cristiano@gmail.com** ou abra uma issue no repositório oficial:
- https://github.com/crisgdo/FlashLang/issues