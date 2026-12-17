# Avaliação de arquitetura — Obra360

## Escopo e retrato atual

O repositório contém dois aplicativos: interface React/TypeScript (`src`) e API Java 21/Spring Boot (`obra360-backend`). A análise cobre os pontos de entrada, organização de pacotes, chamadas HTTP e persistência, composição de dependências e testes presentes no código. Não representa uma auditoria linha a linha de cada regra de negócio ou de segurança.

O backend já tem uma base inspirada em Clean/Hexagonal Architecture: `application/usecase` (81 classes), `application/port/out` (59), `infrastructure` (adaptadores e configuração) e controllers REST (54). Há testes de domínio, aplicação e integração. Ainda assim, a separação é parcial e inconsistente:

- `domain` contém entidades JPA, repositórios Spring Data e serviços anotados com Spring; portanto, o núcleo de negócio conhece frameworks e banco.
- Serviços em `application/service` frequentemente misturam caso de uso, transação, persistência e regras, e alguns são grandes/orquestram muitas responsabilidades.
- Existem adaptadores que chamam diretamente serviços concretos de aplicação em vez de depender apenas de portas, e controllers numerosos com responsabilidades agrupadas por fluxo.
- Uma classe de migração está em `src/main/java/db/migration`, fora do namespace da aplicação.
- A composição Spring está distribuída em várias classes de configuração; falta uma regra geral de arquitetura que impeça dependências internas em direção à infraestrutura.
- Vários controllers e serviços legados ainda obtêm tenant do contexto de segurança diretamente; a porta `CurrentTenantPort` já existe e deve ser adotada aos poucos para reduzir esse acoplamento.
- O montador de detalhes foi movido de `application/service` para `infrastructure/persistence/readmodel/DetalhesCadastroJpaAdapter`, pois executa JPQL e monta uma projeção específica da interface. O controller agora chama `ConsultarDetalhesWorkspace`, que valida os parâmetros, obtém o tenant por porta e delega em `WorkspaceDetailsReadPort`. O catálogo JPQL compartilhado fica na infraestrutura; entidades e JPA não atravessam o limite do caso de uso.
- A consulta do resumo financeiro do projeto foi extraída para `ConsultarResumoFinanceiroProjeto`, uma porta de leitura e um adaptador JPA. O endpoint financeiro e os indicadores de detalhes consomem o mesmo modelo tipado; os nomes de campo da resposta foram mantidos. Outros indicadores e tabelas de detalhes continuam sendo consultas JPQL no adaptador de leitura.
- O resumo operacional do workspace também passou para `ConsultarResumoWorkspace` e `WorkspaceSummaryJpaAdapter`; o controller deixou de executar as quatro consultas JPA dessa operação e mantém os mesmos campos de resposta.
- A listagem paginada comum do workspace foi extraída para `ListarRegistrosWorkspace` e `WorkspaceRecordsJpaAdapter`, com a whitelist de projeções no catálogo de leitura da infraestrutura. O endpoint mantém o envelope JSON; auditoria segue no serviço histórico porque tem filtros próprios. O controller ainda contém outras operações JPA a migrar.
- A busca de opções/autocomplete do workspace foi extraída para `BuscarOpcoesWorkspace`, `WorkspaceOptionsReadPort` e `WorkspaceOptionsJpaAdapter`. A aplicação valida a consulta e resolve o tenant por porta; a infraestrutura mantém a whitelist JPQL e os filtros específicos por recurso, contrato, ordem e projeto. A resposta passou a ter modelo de aplicação e DTO web próprio; o controller ainda faz a autorização HTTP.
- A consulta de engenheiros do workspace agora passa por `ListarEngenheirosWorkspace` e `WorkspaceEngineersReadPort`; `WorkspaceEngineersJpaAdapter` projeta um modelo tipado e o caso de uso resolve o tenant por `CurrentTenantPort`. O formato JSON (`id`, `nome`) e a autorização do endpoint foram preservados. Sessão, histórico de auditoria e outras rotas ainda mantêm responsabilidades de leitura no controller/serviço legado.
- A rota de sessão foi movida para `ConsultarSessaoWorkspace`, com portas para tenant, ator e leitura; `WorkspaceSessionJpaAdapter` converte usuário e empresa para modelos da aplicação, sem expor entidades JPA. A resposta mantém os campos de usuário e os dados públicos da empresa. A ausência da empresa continua sendo HTTP 409 via handler; o controller conserva a autorização de autenticação.
- A listagem de auditoria do workspace agora valida filtros em `ListarAuditoriaWorkspace`, resolve o tenant por porta e consulta `WorkspaceAuditReadPort`; o controller mantém autorização e paginação HTTP. A leitura está em `HistoricoAtividadesAdapter`, o cliente e coleção Mongo em `AuditMongoStore`, e a projeção agendada SQL→Mongo em `AuditSynchronizationJob`, todos sob infraestrutura. A leitura ainda combina fallback Mongo/SQL numa implementação, mas a sincronização e o ciclo de vida do cliente ficaram separados.
- A resposta de auditoria passou a usar `WorkspaceAuditPage` e `WorkspaceAuditActivity` em vez de `Map<String,Object>` no caso de uso, porta e adaptador. O controller converte o modelo para o envelope HTTP existente (`items`, `total`, `page`, `size`), igual ao envelope das listagens comuns.
- As opções de autocomplete também passaram a usar `WorkspaceOption` na aplicação e na porta. O controller converte para `WorkspaceOptionResponse` com omissão de valores nulos, preservando o JSON anterior tanto para opções simples quanto para opções vinculadas a projeto e propostas.
- Os itens da listagem comum agora são `WorkspaceRecord` (ID e atributos) em `WorkspaceRecordsPage`; `WorkspaceRecordResponse` achata os atributos no JSON para manter as colunas dinâmicas consumidas pelo frontend. Os atributos seguem como mapa porque cada recurso tem campos distintos; para eliminar essa flexibilidade, seria necessário criar contratos por recurso e migrar os consumidores em conjunto.
- Os serviços de integrações não dependem mais da classe `IntegrationConfig`, que lia diretamente o Spring `Environment`. Agora usam `IntegrationSettingsPort`, implementada por `EnvironmentIntegrationSettingsAdapter` na infraestrutura. Falta migrar outras dependências de framework desses serviços (HTTP, JPA, `ResponseStatusException`, segurança e agendamento); esta mudança remove apenas o acesso concreto às configurações e traduz a indisponibilidade para HTTP 503 no handler web.
- O envio SMTP de recuperação de senha saiu de `application/service/PasswordMailSender` e passou para `SmtpPasswordDeliveryAdapter`, implementando `PasswordDeliveryPort`. O caso de recuperação depende da porta e os controllers usam a mesma porta para informar disponibilidade; composição e SMTP permanecem na infraestrutura.
- O `WorkspaceController` passou a obter o tenant por `CurrentTenantPort` nas operações de criar e atualizar projeto. Também removi dependências injetadas que não eram usadas (EntityManager, PlanningDates e NotificacaoService), reduzindo o acoplamento do controller; ainda há decisões e conversões HTTP nele, e outros controllers precisam da mesma migração gradual.
- A listagem dedicada de projetos (`WorkspaceObrasController`) também deixou de ler `TenantContext`: `ListObrasPorEmpresa` resolve o tenant por porta, além de validar paginação na aplicação. Atualizei a configuração e o teste unitário existente para a nova assinatura do caso de uso.
- As operações de criar e atualizar projeto também obtêm o usuário por `CurrentActorPort`; o controller não lê mais `Authentication.getName()` para formar comandos de aplicação. As anotações de autorização continuam na borda web.

No frontend há 118 arquivos TS/TSX em seis pastas amplas (`components`, `data`, `hooks`, `services`, `utils`, `src`). A interface real e a demonstração têm composições diferentes. `App.tsx` tem cerca de 900 linhas e usa armazenamento do navegador, enquanto `Workspace.tsx` também acessa `localStorage`, HTTP e realtime. Componentes importam serviços globais diretamente. Não há limites por módulo funcional ou contratos de aplicação explícitos. O TypeScript está com `strict: false`.

## O que falta para Clean Architecture

1. **Núcleo independente:** entidades e políticas de domínio sem JPA/Spring; separar modelos persistidos dos objetos de negócio onde isso trouxer valor.
2. **Casos de uso explícitos:** entrada/saída tipadas, validação e transações na aplicação, sem DTO HTTP ou entidade JPA atravessando a fronteira.
3. **Portas coerentes:** todos os efeitos externos atrás de interfaces pertencentes à aplicação; adaptadores implementam portas, e casos de uso não recebem serviços concretos de infraestrutura.
4. **Adaptadores enxutos:** controllers convertem HTTP para comandos/consultas e delegam; adaptadores de banco traduzem entre modelos e domínio; configuração compõe os grafos.
5. **Módulos por capacidade:** agrupar por negócio (acesso, projetos, compras, medições etc.) para reduzir serviços centrais e dependências cruzadas.
6. **Fronteiras no frontend:** separar apresentação, aplicação, domínio e adaptadores HTTP/browser; agrupar telas e contratos por capacidade e injetar dependências nas composições.
7. **Regras verificáveis:** testes de arquitetura que bloqueiem imports proibidos, mais testes unitários de casos de uso sem Spring/banco.
8. **Migração incremental:** contratos compatíveis e fatias verticais pequenas, mantendo API e comportamento enquanto cada módulo migra.

## Roteiro recomendado

### Fase 1 — governança (parcialmente iniciada)

Expandir `ObraCatalogoArchitectureBoundaryTest`, que hoje protege uma fatia de referência, para cobrir as dependências de todo o domínio e aplicação; documentar desvios conhecidos. Definir uma composição explícita para aplicações real e demo no frontend. Não mover arquivos em massa.

### Fase 2 — fatia de referência (em andamento)

Os cálculos de validação SEFAZ e amortização foram retirados da composição por anotação Spring e passaram a ser construídos pela configuração de infraestrutura. No fluxo de unidades e garantias, os casos de uso reportam erro de entrada por exceção da aplicação; o handler web converte esse erro para HTTP 400. DTOs HTTP próprios convertem requisições e respostas para modelos da aplicação, mantendo os nomes dos campos JSON existentes e aplicando validação na borda. O controller usa `CurrentTenantPort`, cuja implementação de segurança lê o `TenantContext`, e a persistência continua atrás de portas. Existe uma regra automatizada para a fatia de referência, mas ainda falta ampliá-la, validar a fatia por build/testes, criar um modelo de domínio sem JPA para esse módulo e padronizar erros de persistência/negócio. Usar essa fatia como padrão para novas mudanças.

No atendimento, `GerenciarAtendimento` agora é um caso de uso sem Spring/JPA/HTTP. Ele depende de `AtendimentoPort`, `CurrentActorPort` e `CurrentTenantPort`; o adaptador de segurança resolve identidade e tenant, e `AtendimentoJpaAdapter` concentra consultas, persistência e transações. O adaptador devolve modelos da aplicação e registra auditoria por porta, preservando o bloqueio do usuário durante o limite concorrente de solicitações. Os endpoints mantêm `@PreAuthorize` e respostas HTTP com os campos existentes. Ainda falta ampliar os testes isolados e as regras de arquitetura, e replicar esse padrão em outros serviços grandes; entidades JPA seguem no pacote legado `domain.entity` e precisam ser separadas gradualmente dos modelos de domínio.

### Fase 3 — domínios prioritários

Migrar primeiro fluxos críticos e frequentemente alterados: autenticação/sessões, projetos e medições. Remover gradualmente acesso de casos de uso a repositórios Spring e de controllers a serviços genéricos. Preservar entidades e contratos legados durante a transição.

### Fase 4 — frontend por capacidades

Fatiar `Workspace` e `App` por capacidade, mover acesso ao browser para adaptadores e chamadas HTTP para gateways; introduzir casos de uso onde haja regra/orquestração. Ativar TypeScript strict gradualmente por pasta.

### Fase 5 — eliminar legado e endurecer limites

Após cada fluxo migrado e validado, remover caminhos antigos, centralizar a composição e ampliar regras de arquitetura até bloquear toda dependência de domínio/aplicação para frameworks e adaptadores.

## Critérios de conclusão

- Domínio não importa Spring, JPA, HTTP, React nem APIs do navegador.
- Aplicação depende de domínio e portas próprias, nunca de adaptadores concretos.
- Infraestrutura implementa portas e traduz formatos externos.
- UI chama casos de uso; armazenamento e rede não são acessados diretamente por telas.
- Testes de arquitetura cobrem todas as capacidades e falham diante de regressões.
- Casos de uso podem ser testados sem iniciar Spring, banco ou navegador.

## Prioridades imediatas

**P0:** ampliar regras automatizadas de dependência além da fatia piloto e concluir a fatia de referência com validação isolada; mapear serviços/controller por capacidade antes de reestruturar uma aplicação com 54 endpoints e 49 migrações.

**P1:** desacoplar domínio de Spring/JPA (incluindo repositórios e entidades), separar DTOs de persistência e dividir serviços maiores por caso de uso.

**P2:** migrar o frontend para capacidades, reduzir `App.tsx` e `Workspace.tsx`, ativar strict por etapas e cobrir os casos de uso com testes focados.

**Observação:** Clean Architecture é uma direção de dependências e limites testáveis, não uma exigência de criar quatro pastas para cada feature. O estado atual é parcialmente organizado, mas ainda não atende esses critérios de ponta a ponta.
