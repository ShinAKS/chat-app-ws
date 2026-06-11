import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const SERVER_URL = '/ws';

export function createStompClient({ onConnect, onDisconnect, onError }) {
  const client = new Client({
    webSocketFactory: () => new SockJS(SERVER_URL),
    reconnectDelay: 3000,
    onConnect,
    onDisconnect,
    onStompError: onError,
  });
  return client;
}
