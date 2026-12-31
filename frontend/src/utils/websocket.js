import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { TOKEN_KEY } from '../api/axiosClient';

export function createStompClient(onConnect) {
  const token = localStorage.getItem(TOKEN_KEY);
  const wsUrl = import.meta.env.VITE_WS_URL || `${window.location.origin}/ws`;

  const client = new Client({
    webSocketFactory: () => new SockJS(wsUrl),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      if (onConnect) onConnect(client);
    },
  });
  client.activate();
  return client;
}
