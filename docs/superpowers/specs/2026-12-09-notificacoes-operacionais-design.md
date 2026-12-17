# Desenho: notificações operacionais do Obra360

## Objetivo

Fazer o centro de notificações avisar as pessoas certas sobre acontecimentos operacionais importantes e atualizar o sino/tela em tempo real. Os avisos devem corresponder a registros realmente gravados e respeitar a empresa, o projeto e o perfil do destinatário.

## Situação atual

- `NotificacaoService` grava notificações internas no banco e valida empresa e usuário ativo.
- Há chamadas diretas para ocorrências de qualidade e etapas de garantia.
- A notificação de OS depende de Kafka e `MESSAGING_ENABLED`; o padrão de configuração é desligado.
- Criação de projeto, estoque abaixo do mínimo e concessão/revogação de acesso externo não geram notificação.
- SSE já transmite mudanças da empresa para atualizar telas, mas não cria a notificação nem mantém o contador do sino.

## Abordagens consideradas

1. **Adicionar chamadas em cada tela/controlador.** Mais rápido no início, mas mistura regras de destinatário com HTTP e tende a deixar fluxos sem cobertura.
2. **Centralizar a gravação e a resolução de destinatários em serviços de aplicação, dentro da transação da operação, e emitir sinal SSE depois do commit.** Aproveita o SQL e SSE existentes, não depende de Kafka ou provedor externo para avisos internos e permite tratar idempotência num só lugar. **Escolhida**, conforme a preferência do usuário por notificações internas centralizadas e em tempo real.
3. **Usar Kafka como requisito para todas as notificações.** Desacopla consumidores, mas depende de broker configurado e disponível; não atende o piloto Render atual sem serviço adicional.

## Escopo funcional proposto

Criar avisos internos persistidos para eventos operacionais relevantes, sem gerar um aviso para cada edição trivial de campo:

| Evento | Destinatários propostos | Regra |
| --- | --- | --- |
| Projeto criado | Responsáveis atribuídos e gestores da empresa com acesso ao projeto | Só após a criação ser confirmada |
| Material cruza o limite mínimo ou chega a zero | Almoxarifado e responsáveis do projeto | Avisar na transição de normal para baixo/zerado; não repetir em cada movimentação enquanto continuar abaixo |
| Acesso externo concedido ou revogado | Usuário externo afetado e responsáveis administrativos do projeto | Não incluir dados além do necessário para explicar a mudança |
| Funcionário admitido ou vinculado a equipe/projeto | RH e responsáveis da equipe/projeto | Informar nome, equipe e projeto apenas quando esses vínculos existirem; não inventar vínculo a serviço/OS |
| OS criada e atribuída | Encarregado e equipe/responsáveis definidos pela regra atual | Não depender de Kafka para a notificação interna |
| Ocorrência de qualidade/segurança atribuída | Responsável designado e gestor pertinente | Manter a notificação existente e padronizar o fluxo |
| Chamado de garantia e mudanças de etapa | Cliente e responsável técnico conforme a etapa | Manter as notificações existentes e cobrir transições ainda sem aviso |
| Eventos de compras e cronograma | Responsáveis definidos no respectivo fluxo | Incluir apenas transições importantes existentes no software; não emitir mensagens para alterações sem destinatário ou vínculo válido |

Além dos eventos da tabela, mudanças relevantes de responsável, equipe, vínculo, aprovação ou status também notificam os usuários afetados quando o fluxo existente oferece esse dado. Leituras, pesquisas e correções descritivas simples não geram aviso.

## Regras e experiência

- Persistir cada aviso no PostgreSQL dentro da transação do evento, para que não apareça um aviso de uma ação que falhou.
- Incluir chave de deduplicação por evento e destinatário para impedir repetição em retentativas ou chamadas duplicadas.
- Restringir consulta e leitura ao usuário autenticado e à empresa correspondente; usar texto curto sem valores salariais ou outros dados pessoais desnecessários.
- Após o commit, emitir o sinal SSE da empresa. A interface atualiza o contador de não lidas no sino e a lista aberta sem recarregar a página; manter atualização manual como alternativa.
- Nesta etapa, as notificações são apenas internas à plataforma. E-mail, SMS e push não fazem parte do desenho.
- A atualização SSE atual é local ao processo do backend; múltiplas instâncias exigiriam um canal compartilhado e ficam fora deste escopo.

## Fora do escopo

- Alertas para absolutamente toda alteração de cadastro, que gerariam ruído.
- Envio por e-mail, SMS, push ou integração com aplicativos de terceiros.
- Garantir publicação entre várias instâncias do backend sem um transporte compartilhado.
- Criar associação funcionário–OS quando o modelo de dados não possui esse vínculo.

## Critérios de aceite

1. Cada evento implementado gera aviso persistido somente depois que a operação é confirmada.
2. O destinatário vê o novo aviso e o contador é atualizado em tempo real na mesma empresa.
3. Usuários de outra empresa não recebem nem conseguem consultar o aviso.
4. Movimentações repetidas não inundam usuários com o mesmo alerta de estoque baixo.
5. Os fluxos de contratação mostram somente equipe/projeto efetivamente vinculados.
6. A falha/desativação de Kafka não impede avisos internos de OS.
7. O documento não promete avisos para eventos ainda sem gatilho implementado.
