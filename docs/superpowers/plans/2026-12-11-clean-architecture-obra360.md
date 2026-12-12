# Migração do Obra360 para Clean Architecture

O escopo inclui o backend Java e o frontend React. Cada etapa mantém os contratos em uso e valida as regras do contexto antes da próxima extração.

| Etapa | Pontos de entrada e fronteiras | Verificação |
| --- | --- | --- |
| Documentos | `DocumentoOperacionalController` e `DocumentoProjetoController` delegam à aplicação. Portas isolam JPA e arquivos. Migrar também exportações, restauração e exclusão. | Contratos HTTP, autorização, isolamento por empresa e integridade dos arquivos. O catálogo legado continua bloqueado. |
| Identidade e empresas | Extrair casos de uso de `AuthController`, `ContaController` e `ConvitesController`. Separar emissão de tokens, senhas, identidade Google e persistência por portas. | Login, revogação, troca de perfil, convites e isolamento por empresa. |
| Projetos, RH e operação | Dividir os fluxos de `WorkspaceController`, `RecursosHumanosController` e `RhDossieController` por operação. Mapear as entidades nos adaptadores. | Contratos, permissões, arquivos privados e alterações concorrentes. |
| Compras e finanças | Migrar estoque, compras, orçamento, pagamentos e conciliação, preservando as transações de cada operação. | Regras de aprovação, idempotência, reversão e integração com PostgreSQL. |
| Portal, BIM e integrações | Separar atendimento, garantias, modelagem, NF-e, mensageria e auditoria das bibliotecas e serviços externos. | Jornada de cliente, IFC, retentativas, recuperação e auditoria. |
| Frontend por contexto | Extrair portas e regras das telas. Começar com o chat (`ChatPort`, `workspaceChatApi`, `WorkspaceChat`), depois aplicar aos módulos com HTTP direto e separar o domínio BIM dos adaptadores de navegador. | Typecheck, testes de interface e jornadas integradas. |
| Fronteiras globais | Mover os repositórios e entidades JPA restantes para a infraestrutura após migrar seus consumidores. Ampliar as verificações de dependência para todos os módulos. | Suite completa Java, build frontend, testes Playwright e conferência dos contratos. |

Uma fatia está concluída quando a aplicação independe das implementações externas, a composição é feita nas bordas e seus testes verificam o contrato pelo ponto de entrada normal.

## Andamento

- O controller legado de empresas delega consulta e cadastro ao caso de uso `ConsultarECadastrarEmpresas`, composto com `EmpresaCadastroPort` e o adaptador JPA. O fluxo de provisionamento do operador segue separado das rotas bloqueadas.
- As telas de termos, consentimento e privacidade recebem `PrivacyPort`. O adaptador HTTP preserva as rotas, os métodos e o conteúdo enviado.
- Identidade, provisionamento, exportação, exclusão, RH, compras, financeiro, BIM e os demais contextos continuam no escopo.
- Login por senha, cadastro de usuários e provisionamento agora passam por casos de uso e portas. Os adaptadores tratam JPA, transações, senhas e auditoria.
- A validação de prazos é independente do Spring. A configuração injeta o relógio e o adaptador web preserva o erro HTTP 400.
- A recuperação de senha separa geração e validação do token de JPA, transações e SMTP. O fluxo de convites continua no escopo.
- A tela de Integrações e o painel de mensageria usam uma porta para consultar disponibilidade, enviar perguntas autorizadas, consultar a SEFAZ e consultar ou reprocessar falhas. O adaptador HTTP mantém os caminhos, as chaves de idempotência e os tempos limite.
- O consumidor Kafka usa a empresa persistida no evento para autorizar e registrar a notificação. Os testes de Kafka partem de um evento cuja notificação ainda não foi entregue e o teste de garantias verifica a notificação de avaliação pelo identificador do evento.

- A autenticação pelo Google separa verificação do JWT, regras de autorização e transações. O serviço de aplicação verifica se o vínculo existente ou o primeiro acesso foram autorizados. O adaptador JPA conserva o bloqueio do cadastro, a auditoria e a emissão da sessão.

- As cotas de usuários, obras e modelos usam uma porta para consultar consumo protegido por bloqueio. A aplicação decide se há vaga, inclusive ao aceitar um convite que já reservou uma vaga.
- A limitação compartilhada separa as janelas e a geração de chaves do armazenamento JDBC e do agendamento do Spring.
- As telas de Notificações, Qualidade dos Dados e utilização do plano usam portas e adaptadores HTTP.

- A mensageria de ordens de serviço usa um caso de uso independente de JPA. O adaptador mantém o bloqueio do evento, a gravação da notificação e a confirmação de processamento na mesma transação.
- No BIM, geometria, topologia, ambientes, transformação, diagnóstico e comparação de plantas estão no domínio. A consulta de revisões e da versão salva usa uma porta de aplicação.

- Criação, edição e progresso do cronograma usam um caso de uso que valida datas, ordem, medições e marcos. O adaptador JPA conserva os bloqueios, o escopo do projeto, a auditoria e as notificações. O catálogo legado usa uma porta própria.
- O assistente de configuração da obra e o formulário de materiais recebem portas para resumo, equipes, vínculos, dispensas, criação do modelo, cadastro de materiais e consulta por CEP. O teste de interface simula os retornos de lojas.

- O recebimento de NF-e usa uma porta de persistência e recebe a empresa no ponto de entrada. As regras de validação da chave, totais e custo médio ficaram na aplicação e no domínio. O adaptador mantém as transações, os bloqueios do documento e dos materiais, os eventos e a auditoria.
- O fluxo legado de entrada em estoque usa uma porta própria. A tela de Notas fiscais concentra a validação do rascunho na aplicação e usa um adaptador para listar, detalhar, cadastrar, registrar entrada, cancelar e buscar opções.

- O acesso de funcionários separa as regras de criação, vínculo e desligamento do JPA e do codificador de senhas. O adaptador mantém o bloqueio da conta, a auditoria e a atualização da versão da credencial.
- O histórico funcional monta a fotografia cadastral e decide quando registrar admissão, alteração, desligamento ou situação inicial. A porta recebe apenas os campos contratuais e funcionais, e o adaptador grava o histórico na transação do cadastro.
- O dossiê, os seletores de RH, a preparação trabalhista e o portal do colaborador usam portas para consultar dados, manipular documentos, exportar o CSV contábil e consultar ponto e folha.

- O fluxo de requisições de compra separa a seleção de proposta, as alçadas, a emissão, o recebimento e o cancelamento da persistência. O adaptador mantém o bloqueio da requisição e do material, a movimentação, o custo médio, a auditoria e as notificações na mesma transação.
- A tela de gestão recebe uma porta para registros, resumos, seleção de cadastros, operações do pedido e importação do extrato. O parser do CSV bancário está na aplicação, separado da interface e do cliente HTTP.

- A tela de arquivados recebe uma porta para consulta, restauração e exclusão. A interface pede o nome exato antes de enviar a exclusão permanente.
- O atendimento foi extraído para o caso de uso `GerenciarAtendimento`, a porta `AtendimentoPort` e o adaptador JPA. O controller apenas converte autenticação, tenant e DTOs HTTP. Paginação, validação dos filtros, limite de solicitações, controle de versão, escopo por empresa, auditoria e respostas HTTP foram preservados.
- `DocumentManagerView` agora consome `DocumentManagerPort`; a composição entrega o adaptador `documentManagerApi` a partir do ponto de entrada do frontend. A tela não importa diretamente o cliente legado `services/api`.
- A consulta SEFAZ passou para o caso de uso `ConsultarSefaz` e a porta `SefazConsultaPort`. O adaptador HTTP/TLS lê o certificado e trata SOAP/XML na infraestrutura; validação da chave e vínculo do certificado com a empresa são coordenados pelo caso de uso. A resposta mantém o formato existente e o parser XML continua rejeitando DTD e entidades externas.

A busca estática ainda encontra 25 arquivos em `application` com imports diretos de Spring, JPA, repositórios legados ou infraestrutura. Nenhum TSX em `src/components` importa diretamente o cliente legado `services/api`; ainda é necessária a revisão dos adaptadores e serviços compartilhados, além de migrar os contextos restantes. Esses números são indicadores de dependência, não uma declaração de conclusão arquitetural.
