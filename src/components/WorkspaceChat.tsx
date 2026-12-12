import React, { FormEvent, useEffect, useState } from 'react';
import { MessageCircle, RefreshCw, Send } from 'lucide-react';
import type { ChatContact, ChatMessage, ChatPort } from '../application/chat/ChatPort';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';

export function WorkspaceChat({ currentUserId, chat }: { currentUserId: number; chat: ChatPort }) {
  const workspaceRevision = useWorkspaceRefresh();
  const [contacts, setContacts] = useState<ChatContact[]>([]);
  const [selected, setSelected] = useState<number | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    chat.contacts(controller.signal)
      .then((rows) => {
        setContacts(rows);
        setSelected((current) => current ?? rows[0]?.id ?? null);
      })
      .catch((e) => {
        if (!controller.signal.aborted) setError((e as Error).message);
      });
    return () => controller.abort();
  }, [chat, workspaceRevision]);

  useEffect(() => {
    if (selected === null) {
      setMessages([]);
      return;
    }
    const controller = new AbortController();
    setBusy(true);
    setError('');
    chat.messages(selected, controller.signal)
      .then(async (rows) => {
        if (controller.signal.aborted) return;
        setMessages(rows);
        await chat.markRead(selected, controller.signal);
      })
      .catch((e) => {
        if (!controller.signal.aborted) setError((e as Error).message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setBusy(false);
      });
    return () => controller.abort();
  }, [chat, selected, refresh, workspaceRevision]);

  // SSE keeps updates immediate; this small, foreground-only poll is the recovery
  // path for proxies or browsers that silently drop a long-lived stream.
  useEffect(() => {
    if (selected === null) return;
    const controller = new AbortController();
    let inFlight = false;
    const syncConversation = async () => {
      if (inFlight || document.visibilityState === 'hidden') return;
      inFlight = true;
      try {
        const rows = await chat.messages(selected, controller.signal);
        if (controller.signal.aborted) return;
        setMessages((current) => {
          const unchanged = current.length === rows.length && current.every((message, index) => {
            const next = rows[index];
            return message.id === next.id && message.conteudo === next.conteudo && message.lida === next.lida;
          });
          return unchanged ? current : rows;
        });
        if (rows.some((message) => message.destinatarioId === currentUserId && !message.lida)) {
          await chat.markRead(selected, controller.signal);
        }
      } catch {
        // Keep the last conversation visible; SSE reconnect and the next poll retry.
      } finally {
        inFlight = false;
      }
    };
    const timer = window.setInterval(() => void syncConversation(), 4000);
    document.addEventListener('visibilitychange', syncConversation);
    window.addEventListener('focus', syncConversation);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', syncConversation);
      window.removeEventListener('focus', syncConversation);
      controller.abort();
    };
  }, [chat, selected, currentUserId]);

  async function send(event: FormEvent) {
    event.preventDefault();
    if (selected === null || !draft.trim() || busy) return;
    setBusy(true);
    setError('');
    try {
      await chat.send(selected, draft);
      setDraft('');
      setRefresh((value) => value + 1);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const peer = contacts.find((contact) => contact.id === selected);
  return (
    <section className="ws-service-panel" aria-labelledby="workspace-chat-title">
      <div className="ws-title-row">
        <div>
          <p className="ws-eyebrow">COMUNICAÇÃO INTERNA</p>
          <h1 id="workspace-chat-title">Mensagens da equipe</h1>
          <p>Mensagens privadas entre contas ativas da sua empresa.</p>
        </div>
        <button className="ws-secondary" onClick={() => setRefresh((value) => value + 1)} disabled={busy}>
          <RefreshCw size={16} /> Atualizar
        </button>
      </div>
      {error && <p className="ws-alert" role="alert">{error}</p>}
      <div className="ws-chat-layout">
        <aside className="ws-chat-contacts" aria-label="Contatos da empresa">
          {contacts.length ? contacts.map((contact) => (
            <button key={contact.id} className={contact.id === selected ? 'is-selected' : ''}
              onClick={() => setSelected(contact.id)} aria-current={contact.id === selected ? 'true' : undefined}>
              <MessageCircle size={16} />
              <span>{contact.nome}<small>{contact.perfil.replace(/_/g, ' ')}</small></span>
            </button>
          )) : <p className="ws-help">Nenhum outro usuário ativo nesta empresa.</p>}
        </aside>
        <div className="ws-chat-conversation" aria-label={peer ? `Conversa com ${peer.nome}` : 'Conversa'}>
          {peer ? <h2>{peer.nome}</h2> : <h2>Selecione uma pessoa</h2>}
          <div className="ws-chat-messages" aria-live="polite" aria-busy={busy}>
            {messages.length ? messages.map((message) => (
              <article key={message.id} className={message.remetenteId === currentUserId ? 'ws-chat-message own' : 'ws-chat-message'}>
                <p>{message.conteudo}</p>
                <small>{new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(message.enviadaEm))}</small>
              </article>
            )) : <p className="ws-empty">{busy ? 'Carregando conversa…' : 'Ainda não há mensagens nesta conversa.'}</p>}
          </div>
          <form className="ws-chat-compose" onSubmit={send}>
            <label className="sr-only" htmlFor="workspace-chat-draft">Mensagem</label>
            <textarea id="workspace-chat-draft" maxLength={4000} value={draft} onChange={(event) => setDraft(event.target.value)}
              placeholder="Escreva uma mensagem" disabled={!peer || busy} required />
            <button className="ws-primary" disabled={!peer || busy || !draft.trim()}><Send size={16} /> Enviar</button>
          </form>
        </div>
      </div>
    </section>
  );
}

