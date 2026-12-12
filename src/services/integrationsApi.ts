import type { IntegrationsPort } from '../application/integrations/IntegrationsPort';
import { requestApi } from './http';

export const integrationsApi: IntegrationsPort = {
  status: () => requestApi('/v1/workspace/integracoes'),
  ask: (question, consent) => requestApi('/v1/workspace/integracoes/ia', {
    method: 'POST',
    headers: { 'X-Idempotency-Key': crypto.randomUUID() },
    body: JSON.stringify({ pergunta: question, autorizaEnvio: consent }),
  }, 45000),
  queryFiscal: (key) => requestApi('/v1/workspace/integracoes/sefaz', {
    method: 'POST',
    headers: { 'X-Idempotency-Key': crypto.randomUUID() },
    body: JSON.stringify({ chave: key }),
  }, 35000),
  messagingStatus: (signal) => requestApi('/v1/workspace/mensageria', { signal }),
  messagingFailures: (page, size, signal) => requestApi(
    `/v1/workspace/mensageria/falhas?page=${page}&size=${size}`, { signal },
  ),
  replayMessagingFailure: (id) => requestApi(`/v1/workspace/mensageria/falhas/${id}/reprocessar`, { method: 'POST' }),
};
