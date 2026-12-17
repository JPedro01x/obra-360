# Notificações Operacionais Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver reliable, tenant-safe, persisted in-app notifications for important operational events, refreshed live in the notification center and header.

**Architecture:** Reuse the SQL `NotificacaoEntity` table and authenticated `/notificacoes` API. Add idempotent event keys and explicit recipient rules at application-service boundaries; save notices in the same transaction as the business change. Use the existing tenant-scoped SSE stream for refresh after commit, plus reconnect/manual refresh for recovery; do not require Kafka for internal notices.

**Tech Stack:** Java 21, Spring Boot, JPA, PostgreSQL/Flyway, H2 integration tests, React/TypeScript, existing authenticated SSE.

**Spec:** `docs/superpowers/specs/2026-12-09-notificacoes-operacionais-design.md`

## Global Constraints

- Keep notifications internal to the platform; do not add e-mail, SMS, or push providers.
- Resolve recipients from persisted company/project/team relationships; do not accept recipient company IDs from client input.
- Persist the business change and its notices in one transaction.
- Restrict notifications and unread counts to the authenticated user and tenant.
- Do not notify reads, searches, or trivial descriptive edits.
- Do not require Kafka for internal notification delivery.
- Do not invent an employee-to-work-order association that is absent from the data model.

## Review Focus

1. Cross-company or inactive recipients: tests must prove no notice is exposed or delivered.
2. Duplicate retries or repeated inventory mutations below threshold: tests must prove idempotency and no alert flood.
3. Notification creation followed by business transaction rollback: tests must prove both are absent.
4. Realtime disconnect/reconnect: tests must prove the persisted count/list resynchronizes.
5. Hiring without team/project assignment: tests must prove messages do not claim nonexistent relationships.

---

## File Map

- `obra360-backend/src/main/java/br/com/obra360/domain/entity/NotificacaoEntity.java`: idempotency key mapped to SQL.
- `obra360-backend/src/main/resources/db/migration/V48__notificacoes_idempotentes.sql`: nullable event key and tenant/user/event uniqueness.
- `obra360-backend/src/main/java/br/com/obra360/application/service/NotificacaoService.java`: tenant-safe, idempotent persistence and after-commit realtime signal.
- Existing application services/controllers for projects, inventory, external access, HR, service orders, quality, warranty, purchasing, and schedule: event-specific recipient resolution at successful mutation points.
- `obra360-backend/src/test/java/br/com/obra360/infrastructure/security/NotificacoesOperacionaisIntegrationTest.java`: database-backed tenant, event, idempotency, and rollback coverage.
- `src/components/NotificationBell.tsx` (new): unread count and navigation.
- `src/components/Workspace.tsx`: use the live notification bell.
- `src/components/Notifications.tsx`: render refreshed list and maintain mark-as-read behavior.
- `src/hooks/useNotificationCount.ts` (new): load per-user unread count and refresh on workspace SSE/resync.
- `src/components/Notifications.test.tsx` or existing browser test location: bell/list live-refresh interactions.
- `docs/MENSAGERIA.md` and `docs/INTEGRACOES.md`: describe the real notification events and Kafka's optional role accurately.

## Task 1: Idempotent persistence and realtime notification refresh

**Files:**
- Modify: `NotificacaoEntity.java`
- Create: `V48__notificacoes_idempotentes.sql`
- Modify: `NotificacaoService.java`, `NotificacoesController.java`, `WorkspaceChangeStream.java`
- Create: `NotificacoesOperacionaisIntegrationTest.java`
- Create: `NotificationBell.tsx`, `useNotificationCount.ts`
- Modify: `Workspace.tsx`, `Notifications.tsx`

**Interfaces:** `NotificacaoService.sendOnce(Long recipient, String eventKey, String message)`; authenticated API exposes the current user's unread count; the bell refreshes on `useWorkspaceRefresh()` and SSE reconnect.

- [ ] Add failing integration tests for tenant scoping, inactive users, duplicate event keys, rollback behavior, unread count, and mark-as-read.
- [ ] Run the focused integration tests and confirm they fail for the missing behavior.
- [ ] Add nullable event key and a unique constraint/index for `(empresa_id, usuario_id, chave_evento)`; keep existing notices readable.
- [ ] Implement `sendOnce`; reject unknown/inactive/cross-tenant recipients and persist in the caller's transaction.
- [ ] Emit a tenant-scoped refresh signal after the transaction commits so asynchronously produced notices do not race the read.
- [ ] Add unread-count API/UI state; keep the bell badge accessible and update it on SSE refresh/reconnect.
- [ ] Run focused backend and frontend checks and confirm the new tests pass.

## Task 2: Project, access, and employee lifecycle events

**Files:**
- Modify: project creation/update service or `WorkspaceController.java`
- Modify: `ExternalPortalController.java`, `ProjetoConfiguracaoController.java`
- Modify: `RecursosHumanosController.java` and `RhHistoricoService.java` only where recipient context is needed
- Extend: `NotificacoesOperacionaisIntegrationTest.java`

**Interfaces:** Call `sendOnce` with stable event key `project:{id}:created`, `access:{id}:{grant|revoke}`, or `employee:{id}:{admitted|assignment-version}`; resolve active recipients inside the tenant.

- [ ] Add failing tests for project creation, relevant responsible/team reassignment, access grant/revoke, employee admission, and employee team/project linking.
- [ ] Assert recipients, message context, missing relationship behavior, tenant isolation, and duplicate retries.
- [ ] Add notifications after the successful business writes in the existing transaction; include team/project names only when their real links exist.
- [ ] Run the focused integration tests.

## Task 3: Inventory thresholds and service-order events

**Files:**
- Modify: `OperacaoService.java`, relevant inventory movement controller/service, and `MensageriaOrdensService.java` or its caller
- Extend: `NotificacoesOperacionaisIntegrationTest.java`
- Modify: `docs/MENSAGERIA.md`

**Interfaces:** Inventory events use movement ID in the event key; OS uses `ordem:{id}:created` and SQL notification persistence, independent of Kafka.

- [ ] Add failing tests for stock crossing below minimum, stock reaching zero, repeated below-minimum movements, recovery above minimum followed by a new crossing, and OS creation with Kafka disabled.
- [ ] Implement one alert for each real threshold crossing, routed to warehouse/project roles; route new OS to its assigned leader/team recipients.
- [ ] Keep stock calculations and notifications in the same successful transaction; retain Kafka only as optional integration where it has another consumer purpose.
- [ ] Run the focused integration tests.

## Task 4: Quality, warranty, purchasing, and schedule transitions

**Files:**
- Modify: `QualidadeService.java`, `GarantiaWorkflowService.java`
- Modify: purchase/order and schedule services/controllers at existing status transitions
- Extend: `NotificacoesOperacionaisIntegrationTest.java`

**Interfaces:** Event key includes entity ID and transition/version so retries are deduplicated while a later, distinct transition remains notifiable.

- [ ] Add failing tests for quality assignment, warranty creation/assessment/visit/status changes, and the important purchase/schedule transitions available in the existing model.
- [ ] Standardize existing notices through `sendOnce` and add missing events using resolved project/company recipients.
- [ ] Confirm notices do not expose unrelated financial, HR, or personal details.
- [ ] Run focused backend tests.

## Task 5: End-to-end verification and operating documentation

**Files:**
- Modify: `docs/MENSAGERIA.md`, `docs/INTEGRACOES.md`
- Verify: frontend notification behavior and backend integration suite.

- [ ] Run `mvn -o -Dtest=NotificacoesOperacionaisIntegrationTest test`.
- [ ] Run frontend typecheck/build and the targeted notification browser tests.
- [ ] Verify the focused project, access, employee, stock, OS, quality, warranty, procurement, and schedule notices in the UI, including unread badge and reconnect resync.
- [ ] Update docs with exact events and limitations found during implementation; do not claim e-mail/SMS or multi-instance delivery.
