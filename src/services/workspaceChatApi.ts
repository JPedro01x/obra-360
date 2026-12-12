import type { ChatContact, ChatMessage, ChatPort } from '../application/chat/ChatPort';
import { requestApi } from './http';

const chatPath = '/v1/workspace/chat';

export const workspaceChatApi: ChatPort = {
  contacts: (signal) => requestApi<ChatContact[]>(`${chatPath}/contatos`, { signal }),
  messages: (userId, signal) => requestApi<ChatMessage[]>(
    `${chatPath}/mensagens?usuarioId=${userId}`, { signal },
  ),
  markRead: (userId, signal) => requestApi<void>(
    `${chatPath}/conversas/${userId}/lidas`, { method: 'PATCH', signal },
  ),
  send: (userId, content) => requestApi<ChatMessage>(`${chatPath}/mensagens`, {
    method: 'POST',
    body: JSON.stringify({ destinatarioId: userId, conteudo: content }),
  }),
};
