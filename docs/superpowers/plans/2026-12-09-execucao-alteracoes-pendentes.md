# Execução das melhorias de experiência e notificações

## Entregue

- Login Google para conta existente verificado: autentica pela rota de login, preserva o perfil cadastrado e não mostra a ação de vincular. O botão de produção depende de `GOOGLE_CLIENT_ID` configurado no Render.
- Favicon e ícone da casa, estilos responsivos, temas claro/escuro, chat e SSE já estavam no código e foram verificados por build e testes de navegador.
- Notificações operacionais gravadas no mesmo banco/transação da operação, com chave idempotente por destinatário e empresa.
- Eventos ligados: criação e mudança de responsável do projeto; equipe e líder; admissão e vínculo funcionário/projeto/equipe; estoque abaixo do mínimo ou zerado; OS criada, atribuída, mudança de status e encerramento atrasado; acesso externo concedido/revogado; compras; marcos de 25/50/75/100% do cronograma; qualidade; garantia; mensagem privada.
- Aviso da OS usa a mesma chave no envio imediato e no processamento da fila, sem depender de Kafka nem duplicar a notificação.
- Migração `V48__notificacao_idempotencia.sql` adiciona a chave e o índice único. A deduplicação usa `ON CONFLICT` no PostgreSQL e caminho compatível no H2.

## Verificações executadas

- `npm run build` — passou.
- Playwright — 3 passaram: login Google sem seletor/vinculação; diálogo de projeto em 320×740 nos temas claro e escuro; workspace móvel em 390×844.
- Maven — passaram `NotificacaoServiceTest`, `GoogleFirstLoginTest`, `RuntimeStartupIntegrationTest` e `WorkspaceSecurityIntegrationTest#sendingTeamMessageCreatesUnreadNotificationOnlyForRecipient`.
- O teste de inicialização aplicou as 48 migrações no H2; o teste de mensagem confirmou aviso persistido apenas para o destinatário.

## Pendências de ambiente

- Configurar o `GOOGLE_CLIENT_ID` oficial no Render para habilitar o provedor Google publicado. Não há valor disponível no código para substituir essa configuração.
- A validação foi local, em H2 e navegador automatizado. A aplicação de V48 e os eventos ainda não foram exercitados contra o Neon/Render nesta execução.
