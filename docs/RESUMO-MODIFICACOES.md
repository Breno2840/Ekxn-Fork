# Resumo de modificações — Ekxn-Fork

Branch: `security/encrypted-local-database`

## Correção do acesso ao avatar

**Arquivo:** `src/main/java/eu/siacs/conversations/ui/ConversationsOverviewFragment.java`

- O toque no avatar da tela principal abre diretamente `PublishProfilePictureActivity`.
- A primeira conta habilitada é selecionada, seguindo a mesma regra usada para exibir o avatar.
- A geração de avatar continua sendo feita dentro do próprio aplicativo pelo fluxo existente.

## Simplificação do menu principal

**Arquivos:**
- `src/main/res/menu/fragment_global.xml`
- `src/main/java/eu/siacs/conversations/ui/ConversationsOverviewFragment.java`

- Removidas do menu dos três pontinhos as entradas de gerenciamento de contas/conta.
- Mantida somente a opção **Configurações**.
- O gerenciamento de contas continua disponível dentro de Configurações.

## O que não foi alterado

- Criptografia e banco de dados criptografado.
- Funcionalidade de gerenciamento de contas e seus fluxos internos.
- Implementação de geração e publicação de avatar.
- Nenhum seletor de galeria ou arquivos foi adicionado.

## Validação

- Alterações enviadas para a branch indicada.
- Build e teste no dispositivo desta etapa: **pendentes**.

## Identificador próprio do aplicativo

**Arquivo:** `build.gradle`

- Alterado o `applicationId` da variante Conversations para `com.breno2840.ekxnfork`, diferenciando a instalação do Ekxn-Fork do Conversations original.
- Mantido o `namespace` `eu.siacs.conversations` para preservar os pacotes Java/Kotlin, referências `R` e componentes internos sem uma migração ampla e arriscada.
- A variante Quicksy mantém seu identificador próprio, definido separadamente no flavor correspondente.

## Validação do identificador

- Alteração registrada na branch indicada.
- Build de todas as variantes e instalação lado a lado com o original: **pendentes**.

## Correção de dimensionamento da tela de conversa

**Arquivo:** `src/main/res/layout/fragment_conversation.xml`

- A área principal abaixo da barra superior passou a usar `0dp` com `layout_weight="1"`, ocupando somente o espaço vertical restante no `LinearLayout`.
- A lista `messages_view` passou de `wrap_content` para `match_parent`, mantendo as regras existentes de posicionamento acima do snackbar.
- A alteração corrige a distribuição de altura da tela durante a recriação da interface, inclusive na troca entre orientação horizontal e vertical.
- Mantidos os balões, a barra de digitação, anexos, botão de envio, controles de áudio, emojis e demais comportamentos existentes.
- Nenhum código de criptografia, persistência ou envio de mensagens foi modificado.

## Validação da correção de orientação

- Alteração registrada na branch `security/encrypted-local-database`.
- Build Android e teste físico alternando orientação: **pendentes**.

## Reformulação da tela de boas-vindas

**Arquivos:**
- `src/conversations/res/layout/activity_welcome.xml`
- `src/conversations/res/values-pt-rBR/strings.xml`

- A tela passa a apresentar a mensagem **“Conversas que conectam.”** e uma explicação em linguagem mais simples sobre a rede aberta e o uso de contas compatíveis.
- Incluído o convite **“Vamos começar?”** antes das ações.
- Reorganizado o conteúdo com o logotipo centralizado, espaçamento mais amplo e botões de largura integral: ação principal preenchida e ação secundária contornada.
- Mantidos os IDs dos botões e os listeners existentes em `WelcomeActivity`; criar conta continua abrindo a seleção de servidor e usar conta existente mantém o fluxo anterior.
- O logotipo não foi redesenhado nem substituído. A tela continua usando `@drawable/main_logo`, preservando os arquivos PNG existentes em diferentes densidades.

## Validação da tela de boas-vindas

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e teste visual no dispositivo: **pendentes**.

## Correção de recurso da tela de boas-vindas

**Arquivos:**
- `src/main/res/values/strings.xml`
- `src/conversations/res/values-pt-rBR/strings.xml`

- Adicionado o texto padrão em inglês `welcome_action_header`, usado pelo novo layout em todas as configurações de idioma.
- Incluída a tradução de `i_already_have_an_account` para português do Brasil, evitando que o botão secundário apareça em inglês.
- A correção é restrita aos recursos de texto da tela de boas-vindas; nenhuma lógica de conta ou criptografia foi alterada.

## Validação da correção de compilação

- Corrigida a referência de recurso sem valor padrão identificada na revisão do layout.
- Nova compilação: **pendente de execução**.


## Reformulação do fluxo inicial e das telas de conta

**Arquivos:**
- `src/conversations/res/layout/activity_welcome.xml`
- `src/conversations/res/layout/activity_pick_server.xml`
- `src/conversations/res/layout/activity_magic_create.xml`
- `src/conversations/java/eu/siacs/conversations/ui/MagicCreateActivity.java`
- `src/main/res/layout/activity_edit_account.xml`
- `src/conversations/res/values-pt-rBR/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Aplicado o fundo de superfície Material 3 do tema Ekxn às telas de boas-vindas, escolha de provedor, criação de conta e formulário de conta.
- Reformulada a seleção de provedor com hierarquia mais clara, logotipo menor, texto explicativo conciso e duas ações de largura integral.
- Reformulada a criação de conta com espaçamento mais amplo, campos e prévia do endereço XMPP preservados e ação principal de largura integral.
- Removido o título da barra superior na tela de criação para evitar repetição; o título principal permanece no conteúdo e continua podendo mudar para convite de servidor.
- Polido o formulário de conta existente com superfície arredondada, contorno sutil, campos de entrada com cantos mais suaves e barra inferior alinhada ao tema.
- Mantidos os IDs de views, listeners, validação de nome de usuário, criação de conta, seleção de provedor, navegação e fluxo de autenticação.
- Nenhuma lógica de criptografia, armazenamento de chaves ou protocolo foi alterada.

## Validação da reformulação visual

- Alterações enviadas para a branch `security/encrypted-local-database`.
- Compilação e teste visual no dispositivo: **pendentes**.

## Ajuste do título ao adicionar uma conta existente

**Arquivo:** `src/main/res/values-pt-rBR/strings.xml`

- Encurtado o título de **“Adicionar uma conta existente”** para **“Adicionar conta”**, evitando que o texto ultrapasse a largura da barra superior em telas estreitas.
- Alteração somente textual; o fluxo de inclusão e autenticação de contas permanece intacto.
- Nenhuma alteração foi feita na criptografia.

## Reformulação da barra superior da tela de conta

**Arquivo:** `src/main/res/layout/activity_edit_account.xml`

- A barra superior da tela de adicionar/editar conta recebeu fundo de superfície do tema, sem elevação, altura mais confortável e recuo adequado após o ícone de voltar.
- Título passou a usar a tipografia grande do Material You e a cor de texto da superfície; ícone de navegação também acompanha a cor do tema.
- Mantido o título curto **“Adicionar conta”** para evitar que o texto ocupe a largura excessiva da tela.
- Nenhuma navegação, autenticação, lógica de contas ou criptografia foi modificada.
- Build e teste visual desta alteração: **pendentes**.

## Tela de adicionar conta sem barra de título

**Arquivo:** `src/main/java/eu/siacs/conversations/ui/EditAccountActivity.java`

- Na entrada **Já tenho uma conta**, removidos o título da ActionBar e o ícone de seta/voltar da toolbar.
- O retorno passa a ser feito pelo botão ou gesto Voltar do Android; o fluxo existente de limpeza/retorno da Activity continua sendo executado.
- A tela de cadastro de nova conta e a tela de detalhes de contas existentes mantêm seus títulos e navegação próprios.
- Nenhuma lógica de autenticação, contas ou criptografia foi alterada.
- Build e teste no dispositivo: **pendentes**.

## Tela de criação de conta sem barra de título

**Arquivo:** `src/conversations/java/eu/siacs/conversations/ui/MagicCreateActivity.java`

- Aplicado à tela **Criar conta** o mesmo padrão da tela **Já tenho uma conta**: sem título na barra superior e sem seta de navegação.
- O retorno continua disponível pelo botão ou gesto Voltar do Android.
- Mantido o título principal exibido no conteúdo da tela, incluindo o texto específico de convites de servidor.
- Nenhuma lógica de criação de conta, autenticação ou criptografia foi alterada.
- Build e teste visual no dispositivo: **pendentes**.

## Tela de escolha de provedor sem barra de título

**Arquivo:** `src/conversations/java/eu/siacs/conversations/ui/PickServerActivity.java`

- Removidos o título redundante e a seta de navegação da barra superior da tela de escolha de provedor; a descrição e as opções no conteúdo já identificam a etapa.
- Mantido o retorno pelo botão/gesto Voltar do Android, preservando o comportamento existente de retorno à tela de boas-vindas.
- Mantidos os botões de provedor, seus listeners e todo o fluxo de criação de conta.
- Nenhuma lógica de autenticação, contas ou criptografia foi alterada.
- Build e teste visual no dispositivo: **pendentes**.

 
## Identidade visual da tela “Já tenho uma conta”

**Arquivos:**
- `src/main/res/layout/activity_edit_account.xml`
- `src/main/java/eu/siacs/conversations/ui/EditAccountActivity.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Adicionado um cabeçalho visual com ícone, título e descrição acima dos campos de conta e senha.
- O cabeçalho é exibido somente no fluxo **Já tenho uma conta**, sem interferir na criação de conta nem na edição de contas existentes.
- Mantidos os campos, validações, botões, autenticação e navegação existentes.
- Mantida a barra superior sem título e sem seta; o retorno pelo botão/gesto Voltar do Android continua disponível.
- Nenhuma lógica de criptografia, chaves ou armazenamento foi alterada.

## Validação do cabeçalho de conta existente

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e teste visual no dispositivo: **pendentes**.

 
## Cabeçalho da tela de escolha de provedor

**Arquivo:** `src/conversations/res/layout/activity_pick_server.xml`

- Mantida a barra superior sem título e sem seta de navegação.
- Substituído o logotipo grande por um ícone de compartilhamento/rede, com cor primária do tema.
- Reorganizado o cabeçalho com ícone, título **“Escolha onde criar sua conta”** e descrição explicativa centralizados, seguindo o padrão visual da tela de conta existente.
- Mantidos os botões de escolha do conversations.im e de outro provedor, seus IDs e listeners.
- O botão/gesto Voltar do Android continua preservando o retorno à tela de boas-vindas.
- Nenhuma lógica de criação de conta, autenticação ou criptografia foi alterada.

## Validação do cabeçalho de escolha de provedor

- Alteração registrada na branch `security/encrypted-local-database`.
- Build e teste visual no dispositivo: **pendentes**.

## Cabeçalho da tela de cadastro em outro provedor

**Arquivos:**
- `src/main/java/eu/siacs/conversations/ui/EditAccountActivity.java`
- `src/main/res/layout/activity_edit_account.xml`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- A tela aberta pela opção **Outro provedor** agora apresenta um cabeçalho próprio com ícone, título e descrição, seguindo o padrão das outras etapas iniciais.
- Removidos o título e a seta da toolbar nesse fluxo; o retorno continua disponível pelos controles de navegação do Android e pela lógica de retorno já existente.
- O cabeçalho **Use sua conta existente** continua exclusivo do fluxo de login com conta existente. Os dois cabeçalhos são exibidos de forma mutuamente exclusiva.
- Mantidos os campos, botões, validações, registro, autenticação e navegação de contas.
- Nenhuma lógica de criptografia, chaves, banco de dados ou protocolo foi alterada.

## Validação do cadastro em outro provedor

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e teste visual no dispositivo: **pendentes**.


## Novo ícone adaptativo do aplicativo

**Arquivos:**
- `src/main/res/mipmap-anydpi-v26/new_launcher.xml`
- `src/main/res/mipmap-anydpi-v26/new_launcher_round.xml`
- `src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/new_launcher_background.png`
- `src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/new_launcher_foreground.png`

- Integradas as camadas de fundo e primeiro plano preparadas em `artwork/app-icon/adaptive-icon/res`, usando o nome de recurso `new_launcher` já apontado pelo manifesto.
- Os XMLs adaptativos agora referenciam `@mipmap/new_launcher_background` e `@mipmap/new_launcher_foreground`; o recurso monocromático original foi preservado.
- Incluídas as cinco densidades Android disponíveis no pacote de arte.
- Manifestos, identificadores do aplicativo, ícones legados das variantes e criptografia não foram alterados nesta etapa.
- Em Android 8.0 ou superior, o launcher usa as novas camadas adaptativas. Ícones legados para versões anteriores ainda precisam de uma imagem composta própria.

## Validação do novo ícone

- Integração registrada na branch `security/encrypted-local-database`.
- Build, instalação e conferência visual no launcher: **pendentes**.

## Integração completa do novo ícone do Ekxn

**Origem dos arquivos:** `artwork/app-icon/android8/`

**Recursos integrados:**
- `src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/new_launcher*.png`
- `src/main/res/mipmap-anydpi-v26/new_launcher.xml`
- `src/main/res/mipmap-anydpi-v26/new_launcher_round.xml`
- `src/conversations/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/new_launcher.png`
- `src/conversations/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/new_launcher_round.png`

- Integrados os ícones compostos normal e arredondado nas cinco densidades Android, além das camadas de fundo, primeiro plano e versão monocromática na source set principal.
- Os XMLs adaptativos apontam para os recursos `new_launcher_background`, `new_launcher_foreground` e `new_launcher_monochrome`.
- Substituídos também os PNGs legados da source set `src/conversations/res`, que tinham precedência sobre os recursos da source set principal e manteriam o ícone anterior em dispositivos/variantes que os utilizassem.
- Mantidos os nomes `new_launcher` já referenciados pelos manifestos. Nenhum manifesto precisou ser alterado.
- O pacote original permanece preservado em `artwork/app-icon/android8/`.
- Nenhum código de criptografia, banco de dados, autenticação ou protocolo foi alterado.

## Validação da integração do ícone

- Recursos integrados na branch `security/encrypted-local-database`.
- Build Android, instalação e conferência visual em dispositivo: **pendentes**.


## Texto da notificação persistente de conexão

**Arquivos:**
- `src/main/java/eu/siacs/conversations/services/NotificationService.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Substituído o texto técnico com a contagem de contas por **“Mantendo você conectado”** na notificação persistente do serviço.
- Mantidos o título **Ekxn**, o cálculo interno das contas conectadas e a seleção do ícone de conexão/desconexão.
- A notificação continua persistente e o serviço continua responsável por manter a conexão em segundo plano.
- Nenhuma lógica de conexão XMPP, autenticação, criptografia ou banco de dados foi alterada.

## Validação da notificação persistente

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e teste visual no dispositivo: **pendentes**.


## Fixar a notificação persistente de conexão

- Em `NotificationService.createForegroundNotification()`, adicionada a chamada `setOngoing(true)` ao construtor da notificação do serviço em primeiro plano.
- A notificação passa a ser marcada explicitamente como contínua/não descartável pelo gesto comum de deslizar, conforme as regras da versão do Android.
- Preservados o texto **“Mantendo você conectado”**, o ícone dinâmico, as ações existentes e o serviço de conexão em segundo plano.
- Nenhuma lógica de conexão XMPP, autenticação, criptografia ou banco de dados foi alterada.

## Validação da correção da notificação fixa

- Código e documentação atualizados na branch `security/encrypted-local-database`.
- Build, instalação e teste de deslizar a notificação no dispositivo: **pendentes**.


## Reposicionamento do menu principal

**Arquivos:**
- `src/main/res/layout/fragment_conversations_overview.xml`
- `src/main/java/eu/siacs/conversations/ui/ConversationsOverviewFragment.java`

- Movidos os menus dos três pontinhos da barra de pesquisa para uma barra de ferramentas própria, alinhada à direita do cabeçalho superior, ao lado do nome Ekxn.
- A opção **Configurações** e as demais ações existentes continuam usando os mesmos menus e listeners; somente o ponto de ancoragem visual foi alterado.
- A barra de pesquisa deixa de receber o menu de opções, evitando que o popup cubra o campo de pesquisa.
- Nenhuma lógica de contas, conversas, conexão ou criptografia foi modificada.

## Validação do reposicionamento do menu

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e conferência visual no dispositivo: **pendentes**.


## Melhoria da tela de anexos

**Arquivos:**
- `src/main/res/values-pt-rBR/strings.xml`
- `src/main/java/eu/siacs/conversations/utils/UIHelper.java`

- Refinulados os textos da tela **Anexos** para usar termos mais naturais e consistentes em português do Brasil: **Recebimento**, **Envio** e **Baixar automaticamente**.
- Melhoradas as descrições de salvamento na galeria, compressão de imagens, qualidade dos vídeos e envio automático de gravações.
- Padronizada a apresentação dos tamanhos como **KB** e **MB**, em vez de **KiB** e **MiB**. Os limites e cálculos internos continuam usando os mesmos valores em bytes (base 1024); nenhuma regra de download ou compressão foi modificada.
- Nenhuma lógica de criptografia, contas, conexão ou transferência de arquivos foi alterada.

## Validação da tela de anexos

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e conferência visual no dispositivo: **pendentes**.


## Organização visual da tela de anexos

**Arquivos:**
- `src/main/res/xml/preferences_attachments.xml`
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/AttachmentsSettingsFragment.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Agrupada a opção **Salvar na galeria** em uma seção própria chamada **Armazenamento**.
- As seções **Recebimento** e **Envio** agora apresentam descrições curtas para explicar o objetivo de cada grupo.
- O resumo do limite de download automático passa a indicar explicitamente **“Até …”**, mantendo **“Nunca”** quando a função está desativada.
- Mantidos os controles, chaves de preferências, valores em bytes, escolhas de compressão e comportamento de transferência.
- Nenhuma lógica de criptografia, banco de dados, autenticação ou protocolo foi alterada.

## Validação da organização da tela de anexos

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e conferência visual no dispositivo: **pendentes**.


## Preparação da tela de atualizações

**Arquivos:**
- `src/main/res/xml/preferences_main.xml`
- `src/main/res/xml/preferences_updates.xml`
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/UpdatesSettingsFragment.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Adicionada a opção **Atualizações** à tela principal de Configurações, com ícone próprio e descrição.
- Criada uma tela dedicada com o aviso **Em preparação** e as opções planejadas de verificação automática, download em segundo plano e verificação manual.
- Os controles aparecem desativados e sem ações associadas para deixar claro que o atualizador ainda não está funcional.
- Incluídas as traduções em inglês e português do Brasil.
- Nenhuma consulta ao GitHub, download de APK, instalação ou tarefa em segundo plano foi implementada nesta etapa.
- Nenhuma lógica de conexão, contas, criptografia ou banco de dados foi alterada.

## Validação da tela de atualizações

- Estrutura visual e navegação adicionadas à branch `security/encrypted-local-database`.
- Compilação e conferência visual no dispositivo: **pendentes**.


## Atualização dos ícones de estado da conexão

**Arquivos de origem:** `artwork/app-icon/ic_link_24dp.xml` e `artwork/app-icon/ic_link_off_24dp.xml` (branch `main`).

**Arquivos atualizados:**
- `src/main/res/drawable/ic_link_24dp.xml`
- `src/main/res/drawable/ic_link_off_24dp.xml`

- Copiados para os recursos do aplicativo os novos vetores preparados na pasta `artwork/app-icon`.
- O ícone conectado combina o elo de ligação com um pulso de atividade; o ícone desconectado usa o mesmo desenho com uma barra diagonal.
- Mantidos os nomes dos recursos já utilizados por `NotificationService`, portanto a seleção dinâmica entre conectado e desconectado permanece inalterada.
- Os vetores usam traços brancos e transparência no restante, adequados ao uso como pequenos ícones monocromáticos de notificação na barra de status.
- Nenhuma lógica de conexão, notificação, criptografia ou banco de dados foi modificada.

## Validação dos novos ícones de conexão

- Recursos copiados da branch `main` para `security/encrypted-local-database`.
- Compilação e conferência visual na barra de status: **pendentes**.

### Tradução da opção Gerenciar contas
- Adicionada a tradução pt-BR de `manage_accounts_settings_summary` em `src/main/res/values-pt-rBR/strings.xml`.
- O título já utilizava `action_accounts`, que estava traduzido; agora o resumo também aparece em português.
- Não houve alteração no fluxo nem no gerenciamento das contas.
- Build e conferência visual pendentes.

### Ajuste dos ícones de conexão na barra de status
- Removido o traço em zigue-zague que ficava abaixo do elo e deixava o ícone visualmente separado em tamanho reduzido.
- Mantido o elo como símbolo principal; o ícone de desconexão continua com a barra diagonal.
- Nenhuma alteração na lógica de conexão ou nas notificações.
- Build e conferência visual pendentes.


### Integração do raio nos ícones de conexão
- Reintroduzido o raio como parte central do desenho do elo nos ícones conectado e desconectado.
- O raio agora fica dentro da composição do símbolo, em vez de aparecer como um traço separado abaixo dele.
- O ícone desconectado mantém a diagonal sobre o mesmo desenho.
- Mantida a seleção dos recursos e toda a lógica de notificação/conexão.
- Build e conferência visual na barra de status: pendentes.


### Substituição pelos ícones revisados na branch principal
- Copiados os arquivos `ic_link_24dp.xml` e `ic_link_off_24dp.xml` da raiz da branch `main` para `src/main/res/drawable/` nesta branch.
- O desenho revisado usa os nós circulares e suas conexões; a versão desconectada preserva o mesmo símbolo com a diagonal segmentada.
- Substituída a tentativa anterior de integrar um raio ao elo. Os recursos continuam com os mesmos nomes usados pelo serviço de notificações.
- Nenhuma lógica de conexão, notificação ou criptografia foi modificada.
- Build e conferência visual na barra de status: pendentes.


### Ajustes responsivos em Anexos e no campo de mensagem
- Encurtados os resumos das categorias Armazenamento, Recebimento e Envio para evitar reticências em telas estreitas, mantendo a explicação de cada seção.
- Compactados os botões de emoji e anexo no compositor de mensagens, reduzindo dimensões e espaçamentos internos para liberar largura ao texto de entrada.
- Mantidos o texto "Mensagem criptografada", os ícones, as ações e o comportamento de envio; a alteração é somente de layout.
- Nenhuma lógica de criptografia, conexão ou armazenamento foi modificada.
- Build e conferência em diferentes proporções de tela: pendentes.


### Espaçamento entre balões de mensagens agrupadas
- Ajustado `bubble_vertical_padding_minimum` de 0dp para 3dp, criando uma separação vertical sutil entre balões consecutivos que pertencem ao mesmo agrupamento.
- Mantido o espaçamento padrão das mensagens não agrupadas e preservados cores, formatos, avatares e comportamento da conversa.
- Nenhuma lógica de mensagens ou criptografia foi alterada.
- Build e conferência visual no aparelho: pendentes.


## Reformulação visual da tela durante a chamada

**Arquivo:**
- `src/main/res/layout/activity_rtp_session.xml`

- Reorganizado o cabeçalho da chamada com nome do contato centralizado, identificação XMPP em segundo plano visual e barra superior integrada à superfície do tema.
- Criada uma apresentação central mais equilibrada para o avatar, com superfície circular, contorno discreto e melhor hierarquia para o tempo de chamada.
- Reformulado o painel inferior de controles com superfície arredondada, contorno sutil e botão de encerramento em destaque.
- Ajustadas dimensões e espaçamentos dos botões de atender, recusar, encerrar, microfone, áudio, vídeo e alternância de câmera, mantendo os IDs utilizados pelo binding.
- Atualizados os acabamentos do aviso de compatibilidade, indicador de verificação, prévia da câmera local e identificação da conta.
- Preservados os componentes e IDs esperados por `RtpSessionActivity`, incluindo estados de chamada, permissões, áudio/vídeo, Picture-in-Picture e ocultação automática dos controles durante chamadas de vídeo.
- Nenhuma alteração foi feita na lógica de chamadas, conexão XMPP, autenticação ou criptografia.

## Validação da tela durante a chamada

- Alterações registradas na branch `security/encrypted-local-database`.
- Compilação, instalação e teste visual em chamadas reais de áudio e vídeo: **pendentes**.


## Reorganização da tela principal de Configurações

**Arquivos:**
- `src/main/res/xml/preferences_main.xml`
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/MainSettingsFragment.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Reagrupadas as entradas em seções com hierarquia mais clara: Conta; Aparência e interação; Privacidade e proteção; Notificações e mídias; Conexão e dados.
- Mantidas as mesmas telas, fragments, chaves de preferências e ações existentes.
- A entrada de Atualizações permanece no código e na tela própria, mas fica temporariamente oculta na página principal até que a função de atualização esteja implementada.
- UnifiedPush continua condicionado à existência de um servidor push padrão, como antes.
- Nenhuma opção funcional foi removida e nenhum valor armazenado foi alterado.
- Nenhuma lógica de criptografia, autenticação, conexão XMPP ou armazenamento foi modificada.

## Validação da nova organização das Configurações

- Alterações registradas na branch `security/encrypted-local-database`.
- Build e conferência visual no dispositivo: **pendentes**.


## Reformulação da página inicial de Configurações

**Arquivos:**
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/MainSettingsFragment.java`
- `src/main/java/eu/siacs/conversations/ui/activity/SettingsActivity.java`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Substituída a lista principal tradicional de preferências por uma página própria, com cabeçalho, descrição e cartões discretos para as categorias.
- Cada opção mantém seu destino original; Gerenciar contas continua abrindo o gerenciamento de contas, e Sobre continua abrindo a tela de créditos/licenças.
- Mantida a condição de exibição do UnifiedPush conforme a disponibilidade do servidor padrão.
- Os cartões usam atributos de cor do tema Material 3, acompanhando as versões clara e escura sem cores fixas para superfícies.
- A navegação para telas secundárias continua usando os fragments existentes e a pilha de retorno da atividade.
- Nenhuma chave, valor de preferência, lógica de conta, conexão ou criptografia foi alterada.
- Build e conferência visual em temas claro/escuro e telas estreitas: **pendentes**.


## Cabeçalhos padronizados nas telas secundárias de Configurações

**Arquivos:**
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/XmppPreferenceFragment.java`
- `src/main/java/eu/siacs/conversations/ui/activity/SettingsActivity.java`
- `src/main/res/xml/preferences_{attachments,availability,backup,connection,interface,interface_bubbles,notifications,privacy,security,up,updates}.xml`
- `src/main/res/values/strings.xml`
- `src/main/res/values-pt-rBR/strings.xml`

- Criado um cabeçalho compartilhado para as telas secundárias baseadas em `XmppPreferenceFragment`, usando o título definido pela própria tela.
- O título da toolbar foi ocultado para evitar repetição: o cabeçalho do conteúdo identifica a seção e a seta superior permanece como controle de retorno.
- Incluídos títulos localizados para as seções em inglês e português do Brasil.
- Encurtadas as descrições das categorias na página inicial para facilitar a leitura em telas estreitas.
- Mantidos os fragments, controles, chaves, valores e listeners existentes. A camada de apresentação não altera o comportamento das preferências.
- Nenhuma lógica de criptografia, autenticação, conexão ou armazenamento foi modificada.
- Build e validação visual das telas secundárias: **pendentes**.

- As telas secundárias agora compartilham um painel Material 3 com cantos arredondados e contorno discreto, mantendo os controles de preferências originais dentro dele.
- O painel e os cabeçalhos usam cores de superfície e contorno do tema ativo, para acompanhar os modos claro e escuro.
- A tela de Atualizações também foi migrada para a classe-base compartilhada, mantendo sua estrutura e seus controles desativados.



### Correção de compilação — Configurações

- O build #234 identificou uma referência inválida ao atributo `colorPrimary` da biblioteca Material.
- A referência foi ajustada para o atributo compatível de AppCompat em `MainSettingsFragment.java`.
- Aguardando novo resultado do GitHub Actions para confirmar a compilação.


## Reformulação das telas de contas, avatar e perfil do contato

**Arquivos:**
- `src/main/res/layout/activity_manage_accounts.xml`
- `src/main/res/layout/item_account.xml`
- `src/main/res/layout/activity_edit_account.xml`
- `src/main/res/layout/activity_publish_profile_picture.xml`
- `src/main/res/layout/activity_contact_details.xml`
- `src/main/res/values/themes.xml`
- `src/main/java/eu/siacs/conversations/ui/fragment/settings/MainSettingsFragment.java`
- `src/conversations/res/values/colors-themed.xml`
- `src/quicksy/res/values/colors-themed.xml`

- A lista de contas recebeu espaçamento mais confortável e linhas com superfície discreta, mantendo alternância de conta, estado da conexão, menu contextual e ações existentes.
- O formulário de conta foi refinado com margens e painel mais consistentes, preservando campos, validações, avisos, opções de registro e controles de servidor.
- A publicação de avatar foi reorganizada em um painel central, mantendo prévia, geração aleatória, visibilidade para contatos, aviso de estado, cancelar, publicar e exclusão pelo menu.
- O perfil do contato recebeu cartões com superfícies e contornos consistentes; o endereço XMPP agora pode ocupar a largura disponível em telas estreitas. Mídias, chaves, presença, tags e ações continuam nos mesmos componentes.
- O destaque de pressionamento foi suavizado nos temas claro e escuro, com cores de ripple discretas também disponíveis na variante Quicksy. As linhas da página principal de Configurações agora usam o seletor de toque resolvido pelo tema, em vez do seletor genérico do Android que causava o realce forte.
- Os IDs de views existentes nos cinco layouts foram comparados com a versão anterior; nenhuma remoção de ID foi identificada.
- Nenhuma classe de lógica, protocolo, autenticação, armazenamento de chaves ou criptografia foi alterada.

## Validação desta etapa

- Revisão estrutural dos layouts e preservação dos IDs: concluída.
- Build Android e teste visual/funcional no dispositivo: pendentes.
