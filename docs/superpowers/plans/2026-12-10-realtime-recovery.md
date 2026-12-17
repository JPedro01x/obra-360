# Atualização em tempo real — plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Manter as telas atualizadas sem recarregar a página, inclusive quando a conexão SSE falhar temporariamente.

**Architecture:** Manter SSE autenticado e isolado por empresa como caminho imediato. Durante falhas/reconexões, emitir um sinal de sincronização para as telas ativas refazerem suas consultas HTTP; a repetição respeita o backoff existente.

**Tech Stack:** React, TypeScript, Spring Boot, Playwright.

**Spec:** `docs/superpowers/specs/2026-12-09-notificacoes-operacionais-design.md` (regras de SSE, recuperação e atualização sem recarregar a página).

## Global Constraints

- Não enviar conteúdo de negócio pelo SSE; ele continua sendo apenas um sinal de invalidação.
- Manter autenticação e isolamento por empresa no servidor.
- Não fazer polling quando a conexão SSE estiver funcionando.

## Review Focus

- SSE indisponível temporariamente enquanto dados novos são gravados: tela ativa deve recuperar os dados sem recarga.
- SSE funcionando normalmente: alterações devem continuar atualizando telas ativas.
- Reconexões repetidas: não deixar múltiplas conexões ou consultas ilimitadas.

---

### Task 1: Recuperação automática de telas durante falha do SSE

**Files:**
- Modify: `src/services/realtime.ts`
- Test: `tests/e2e/workspace-real.spec.ts`

**Interfaces:**
- Consumes: `emitResync()` e listeners já usados por `useWorkspaceRefresh()`.
- Produces: sincronização das telas ativas após erro de conexão, antes do próximo retry com backoff.

- [x] Escrever teste Playwright que simula indisponibilidade do endpoint SSE, grava dados no mock da API e verifica que a tela ativa os mostra sem recarregar.
- [ ] Rodar o teste e confirmar falha porque a tela permanece desatualizada. **Pendente:** o processo ficou preso preparando o Vite, antes de executar o caso.
- [x] Emitir `RESYNC_EVENT` quando a tentativa SSE falhar, antes da espera com backoff.
- [ ] Rodar o teste focado e o build TypeScript/Vite. **Parcial:** `npm run typecheck` e os 2 testes existentes do parser SSE passaram; o build e o teste focado ficaram sem progresso durante a transformação do bundle.
