# Clean Architecture completa — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Migrar todos os módulos do backend Obra360 para Clean Architecture sem alterar contratos HTTP, autorização, eventos, integrações ou persistência existente.

**Architecture:** Aplicar dependência para dentro: domínio puro, casos de uso e portas na aplicação, adaptadores de entrada/saída na infraestrutura e configuração Spring no bootstrap. Migrar contextos funcionais em fatias verticais, mantendo DTOs e rotas na borda e convertendo entidades JPA somente nos adaptadores.

**Tech Stack:** Java 21, Spring Boot, JPA/Hibernate, PostgreSQL/Flyway, MongoDB, Kafka, JUnit 5, React/TypeScript, Playwright.

**Spec:** `docs/superpowers/specs/2026-12-10-clean-architecture-completa-design.md`

## Global Constraints

- Preservar caminhos, métodos, status HTTP, JSON, autenticação, cookies/sessões, isolamento por empresa, permissões e semântica dos erros.
- Preservar as tabelas, migrações Flyway, mensagens e payloads de eventos existentes; não executar alterações em banco externo.
- Domínio não importa Spring, JPA, HTTP, MongoDB, Kafka ou infraestrutura.
- Aplicação depende apenas do domínio e de contratos próprios; não expõe entidades JPA nem tipos de framework.
- Controllers não acessam EntityManager, JdbcTemplate, repositórios de persistência ou entidades JPA.
- Toda regra migrada tem teste escrito antes da implementação e teste de contrato/integridade correspondente.
- Nenhuma exceção temporária de dependência permanece na conclusão.

## Review Focus

- Usuário de outra empresa tenta acessar recurso — deve continuar bloqueado; testar em cada contexto migrado.
- Perfil sem permissão executa comando — status e payload de negação permanecem iguais; testar no adaptador REST.
- Cliente omite ou envia campo inválido — validação e resposta HTTP permanecem compatíveis; testar contrato.
- Banco, Mongo, Kafka, arquivo ou provedor fica indisponível — o caso de uso preserva transação/fallback documentado; testar portas e adaptadores.
- Evento ou gravação duplicada/repetida — idempotência e efeitos persistidos permanecem iguais; testar concorrência onde aplicável.

---

### Task 1: Inventário executável e regras arquiteturais globais

**Files:** `obra360-backend/src/test/java/br/com/obra360/architecture/`, `docs/architecture/clean-architecture-migration-map.md`.

- [ ] Escrever testes de fronteira que detectem dependências proibidas em `domain`, `application` e adaptadores REST, incluindo imports e nomes totalmente qualificados.
- [ ] Executar os testes e registrar as violações existentes agrupadas por contexto antes de adicionar qualquer regra que exija migração concluída.
- [ ] Documentar o mapa de migração de todos os controllers, serviços, entidades e repositórios legados, com módulos já limpos e pendentes.
- [ ] Transformar o teste em bloqueio global apenas quando cada contexto estiver migrado; não mascarar pendências com uma allowlist permanente.

### Task 2: Persistência como adaptador, mantendo esquema e contratos

**Files:** `obra360-backend/src/main/java/br/com/obra360/domain/repository/`, entidades JPA, `infrastructure/persistence/`, importadores e testes relacionados.

- [ ] Identificar entidades e repositórios usados em cada contexto e adicionar testes de mapeamento/contrato antes da movimentação.
- [ ] Mover implementações Spring Data, consultas SQL e entidades de persistência para pacotes de infraestrutura sem alterar nomes físicos de tabelas/colunas.
- [ ] Criar modelos de domínio e portas de saída somente para operações de negócio utilizadas; mapear entidades nos adaptadores.
- [ ] Executar testes PostgreSQL/H2 e confirmar que Flyway não ganhou migração desnecessária e que JSON das APIs não mudou.

### Task 3: Obras, projetos, cronograma, equipes e ordens de serviço

**Files:** controllers correspondentes, `application/service/`, novos casos de uso/portas/modelos, adaptadores JPA e testes `Operacao*`, `Workspace*`, cronograma e projeto.

- [ ] Criar testes de caracterização para CRUD, arquivamento, configuração da obra, responsáveis, equipe, cronograma, eventos em tempo real e notificações vinculadas.
- [ ] Migrar cada operação de leitura/escrita para casos de uso e portas; deixar controller como tradutor de DTO e resposta HTTP.
- [ ] Cobrir isolamento multiempresa, permissões, validações, idempotência e concorrência sem alterar rotas.
- [ ] Remover acesso direto às entidades/repositórios do contexto e rodar testes de integração do módulo.

### Task 4: Estoque, compras, fornecedores, cotações e notas fiscais

**Files:** `EstoqueController`, `ComprasController`, `SuprimentosB2BController`, `NfeWorkspaceController`, serviços e adaptadores de persistência/provedores.

- [ ] Adicionar testes de caracterização para recebimento, saldo, movimentação, aprovação, cotação, pedido, consulta fiscal e eventos.
- [ ] Extrair regras para domínio/casos de uso e encapsular PostgreSQL, Mongo, Kafka, arquivos e SEFAZ em portas/adaptadores.
- [ ] Testar transações, duplicidade, limites de empresa e indisponibilidade dos provedores.
- [ ] Verificar contratos HTTP, consultas, nomes/payloads de mensagens e ausência de JPA nos controllers/casos de uso.

### Task 5: Recursos humanos, usuários, autenticação, sessões e permissões

**Files:** controllers `RecursosHumanosController`, `RhDossieController`, `AuthController`, `GoogleIdentityController`, `SessoesController`, `ContaController`, `ColaboradorController`, segurança e serviços envolvidos.

- [ ] Caracterizar login, renovação persistente, revogação, Google, convites, RH, autorização por perfil e dados privados.
- [ ] Criar portas de identidade, sessão, armazenamento de credenciais e acesso a dados; manter hashes, cookies e regras atuais nos adaptadores.
- [ ] Migrar regras de negócio e validação de RH/acesso para domínio e casos de uso independentes de Spring.
- [ ] Executar testes de contrato, tenant, concorrência e sessão em PostgreSQL isolado; confirmar que nenhum segredo ou senha entra em DTO/log.

### Task 6: Clientes, contratos, unidades, qualidade, garantia, atendimento e finanças

**Files:** controllers correspondentes e serviços de aplicação/domínio, portas/adaptadores e testes integrados.

- [ ] Caracterizar fluxos e transições de estado antes da migração.
- [ ] Migrar operações para casos de uso e portas com modelos sem dependência de framework.
- [ ] Cobrir visibilidade externa, direitos por empresa, estados inválidos, exportação/exclusão e regras financeiras.
- [ ] Confirmar compatibilidade da API e remover persistência direta dos adaptadores de entrada.

### Task 7: Documentos, integrações, mensagens, notificações, auditoria e provisionamento

**Files:** controllers restantes, serviços, tarefas agendadas, consumidores Kafka, integração Mongo, arquivos, e-mail/Google/IA/SEFAZ e testes.

- [ ] Caracterizar armazenamento/recuperação de documentos, mensagens, notificações, logs, eventos e operação de empresa.
- [ ] Isolar todos os sistemas externos atrás de portas e mover agendamento/consumo de eventos para adaptadores de entrada.
- [ ] Testar escopo multiempresa, autorização, deduplicação, comportamento de fallback e falha parcial.
- [ ] Migrar os fluxos restantes e remover cada dependência externa de domínio/aplicação.

### Task 8: Bloqueio arquitetural global e validação final

**Files:** testes de arquitetura, `pom.xml` se dependência de teste for necessária, CI, documentação técnica.

- [ ] Ativar teste global obrigatório sem allowlist de violações e provar que ele falha para uma dependência proibida em cada camada.
- [ ] Executar `mvn clean verify`, testes PostgreSQL/Mongo/Kafka aplicáveis, build/typecheck do frontend e suítes E2E disponíveis.
- [ ] Comparar contratos de API, migrações, eventos e permissões com a linha de base; corrigir qualquer divergência com TDD.
- [ ] Atualizar diagrama/documentação para refletir a arquitetura efetiva e registrar limitações externas que não sejam arquitetura.
- [ ] Revisar o diff completo e só declarar a migração completa com zero violações e todos os testes pertinentes aprovados.
