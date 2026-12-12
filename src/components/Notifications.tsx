import React, { useEffect, useState } from 'react';
import type { NotificationPage, NotificationsPort } from '../application/notifications/NotificationsPort';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
export function Notifications({ notifications }: { notifications: NotificationsPort }) {
  const workspaceRevision = useWorkspaceRefresh();
  const [data, setData] = useState<NotificationPage | null>(null);
  const [page, setPage] = useState(0),
    [revision, setRevision] = useState(0);
  const [error, setError] = useState(''),
    [busy, setBusy] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    setError('');
    setData(null);
    notifications.list(page, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setData(result);
      })
      .catch((e) => {
        if (!controller.signal.aborted) setError(e.message);
      });
    return () => controller.abort();
  }, [notifications, page, revision, workspaceRevision]);
  async function read(id: number) {
    setBusy(true);
    setError('');
    try {
      await notifications.markRead(id);
      setRevision((value) => value + 1);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <section className="ws-service-panel">
      <h1>Notificações</h1>
      <p>Avisos internos de ocorrências e chamados atribuídos a você.</p>
      <button className="ws-secondary" onClick={() => setRevision((value) => value + 1)}>
        Atualizar notificações
      </button>
      {error && (
        <p className="ws-alert" role="alert">
          {error}
        </p>
      )}
      {data ? (
        <>
          <p>{data.naoLidas} não lidas</p>
          {data.items.length ? (
            <ul>
              {data.items.map((item) => (
                <li key={item.id}>
                  <p>{item.mensagem}</p>
                  <small>{new Date(item.criadoEm).toLocaleString('pt-BR')}</small>{' '}
                  {item.lidoEm ? (
                    <span>Lida</span>
                  ) : (
                    <button
                      className="ws-secondary"
                      disabled={busy}
                      onClick={() => void read(item.id)}
                    >
                      Marcar como lida
                    </button>
                  )}
                </li>
              ))}
            </ul>
          ) : (
            <p>Nenhuma notificação disponível.</p>
          )}
          <footer className="ws-table-footer">
            <span>Página {page + 1}</span>
            <div>
              <button
                className="ws-secondary"
                disabled={page === 0}
                onClick={() => setPage((value) => value - 1)}
              >
                Notificações anteriores
              </button>
              <button
                className="ws-secondary"
                disabled={(page + 1) * 25 >= data.total}
                onClick={() => setPage((value) => value + 1)}
              >
                Próximas notificações
              </button>
            </div>
          </footer>
        </>
      ) : (
        !error && <p role="status">Consultando notificações…</p>
      )}
    </section>
  );
}
