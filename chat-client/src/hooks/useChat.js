import { useEffect, useRef, useState, useCallback } from 'react';
import { createStompClient } from '../lib/stompClient';

const API = '/api';

export function useChat(username) {
  const clientRef = useRef(null);
  const [connected, setConnected] = useState(false);
  // rooms: { [chatId]: { name: string, messages: ChatMessage[] } }
  const [rooms, setRooms] = useState({});
  const [privateMessages, setPrivateMessages] = useState([]);
  const [activeRoom, setActiveRoom] = useState(null); // chatId UUID string
  const subscriptionsRef = useRef({});               // chatId -> STOMP subscription

  const addMessage = useCallback((chatId, msg) => {
    setRooms(prev => {
      if (!prev[chatId]) return prev;
      return {
        ...prev,
        [chatId]: { ...prev[chatId], messages: [...prev[chatId].messages, msg] },
      };
    });
  }, []);

  useEffect(() => {
    if (!username) return;

    const client = createStompClient({
      onConnect: () => {
        setConnected(true);
        client.publish({
          destination: '/app/chat.register',
          body: JSON.stringify({ sender: username }),
        });
        client.subscribe(`/user/${username}/queue/messages`, (frame) => {
          setPrivateMessages(prev => [...prev, JSON.parse(frame.body)]);
        });
      },
      onDisconnect: () => setConnected(false),
      onError: (err) => console.error('STOMP error', err),
    });

    client.activate();
    clientRef.current = client;
    return () => client.deactivate();
  }, [username]);

  const joinRoom = useCallback(async (roomName) => {
    const client = clientRef.current;
    if (!client?.connected) return;

    // Resolve chatId (creates room / adds participant if needed)
    const res = await fetch(`${API}/chats/room`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name: roomName, userId: username }),
    });
    if (!res.ok) { console.error('Failed to join room', roomName); return; }
    const { chatId, name } = await res.json();

    // Already subscribed — just switch active room
    if (subscriptionsRef.current[chatId]) {
      setActiveRoom(chatId);
      return;
    }

    // Fetch history; API returns newest-first, reverse to oldest-first for display
    let history = [];
    try {
      const histRes = await fetch(`${API}/chats/${chatId}/messages?size=100`);
      if (histRes.ok) {
        const page = await histRes.json();
        history = page.content.reverse().map(m => ({
          type: 'CHAT',
          messageId: m.messageId,
          sender: m.senderId,
          content: m.content,
          timestamp: m.sentAt,
          roomId: m.chatId,
        }));
      }
    } catch (e) {
      console.warn('Could not load history', e);
    }

    setRooms(prev => ({ ...prev, [chatId]: { name, messages: history } }));

    const sub = client.subscribe(`/topic/room/${chatId}`, (frame) => {
      addMessage(chatId, JSON.parse(frame.body));
    });
    subscriptionsRef.current[chatId] = sub;

    client.publish({
      destination: `/app/chat.join/${chatId}`,
      body: JSON.stringify({ sender: username, roomId: chatId }),
    });

    setActiveRoom(chatId);
  }, [username, addMessage]);

  const leaveRoom = useCallback((chatId) => {
    subscriptionsRef.current[chatId]?.unsubscribe();
    delete subscriptionsRef.current[chatId];
    setRooms(prev => {
      const next = { ...prev };
      delete next[chatId];
      return next;
    });
    setActiveRoom(r => (r === chatId ? null : r));
  }, []);

  const sendToRoom = useCallback((chatId, content) => {
    clientRef.current?.publish({
      destination: `/app/chat.send/${chatId}`,
      body: JSON.stringify({ sender: username, content, roomId: chatId }),
    });
  }, [username]);

  const sendPrivate = useCallback((recipient, content) => {
    clientRef.current?.publish({
      destination: '/app/chat.private',
      body: JSON.stringify({ sender: username, recipient, content }),
    });
  }, [username]);

  return {
    connected,
    rooms,
    privateMessages,
    activeRoom,
    setActiveRoom,
    joinRoom,
    leaveRoom,
    sendToRoom,
    sendPrivate,
  };
}
