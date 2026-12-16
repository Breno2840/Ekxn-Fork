# Resumo de modificações — Ekxn-Fork

Branch: `security/encrypted-local-database`

## Correção do acesso ao avatar

**Arquivo:** `src/main/java/eu/siacs/conversations/ui/ConversationsOverviewFragment.java`

- O toque no avatar da tela principal deixou de abrir **Gerenciar contas**.
- Agora seleciona a primeira conta habilitada, seguindo a mesma regra usada para exibir o avatar na tela principal.
- Abre diretamente `PublishProfilePictureActivity`, passando o JID da conta selecionada.
- A geração de avatar continua sendo feita dentro do próprio aplicativo pelo fluxo já existente.

## O que não foi alterado

- Criptografia e banco de dados criptografado.
- Gerenciamento de contas.
- Implementação de geração e publicação de avatar.
- Nenhum seletor de galeria ou arquivos foi adicionado.

## Validação

- Alteração enviada para a branch indicada.
- Build e teste no dispositivo: **pendentes**.
