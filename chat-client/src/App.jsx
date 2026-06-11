import { useState } from 'react';
import LoginScreen from './components/LoginScreen';
import Sidebar from './components/Sidebar';
import MessageList from './components/MessageList';
import MessageInput from './components/MessageInput';
import { useChat } from './hooks/useChat';

export default function App() {
  const [username, setUsername] = useState(null);
  const [dmRecipient, setDmRecipient] = useState(null);

  const {
    connected,
    rooms,
    privateMessages,
    activeRoom,
    setActiveRoom,
    joinRoom,
    leaveRoom,
    sendToRoom,
    sendPrivate,
  } = useChat(username);

  if (!username) {
    return <LoginScreen onLogin={setUsername} />;
  }

  const privateActive = dmRecipient !== null;

  const handleSelectRoom = (chatId) => {
    setActiveRoom(chatId);
    setDmRecipient(null);
  };

  const handleSelectPrivate = (user) => {
    setDmRecipient(user);
    setActiveRoom(null);
  };

  const handleSend = (content) => {
    if (privateActive) {
      sendPrivate(dmRecipient, content);
    } else if (activeRoom) {
      sendToRoom(activeRoom, content);
    }
  };

  const currentMessages = privateActive
    ? privateMessages.filter(m => m.sender === dmRecipient || m.recipient === dmRecipient)
    : rooms[activeRoom]?.messages ?? [];

  const activeRoomName = rooms[activeRoom]?.name;
  const panelTitle = privateActive
    ? `DM: ${dmRecipient}`
    : activeRoomName
    ? `#${activeRoomName}`
    : null;

  const sendDisabled = !connected || (!activeRoom && !privateActive);

  // Build joined rooms as [{chatId, name}] for the sidebar
  const joinedRooms = Object.entries(rooms).map(([chatId, { name }]) => ({ chatId, name }));

  return (
    <div className="app-layout">
      <Sidebar
        username={username}
        connected={connected}
        joinedRooms={joinedRooms}
        activeRoom={activeRoom}
        onSelectRoom={handleSelectRoom}
        onJoinRoom={joinRoom}
        onLeaveRoom={leaveRoom}
        onSelectPrivate={handleSelectPrivate}
        privateActive={privateActive}
      />

      <main className="chat-panel">
        {panelTitle ? (
          <>
            <header className="chat-header">{panelTitle}</header>
            <MessageList messages={currentMessages} currentUser={username} />
            <MessageInput
              onSend={handleSend}
              disabled={sendDisabled}
              placeholder={`Message ${panelTitle}…`}
            />
          </>
        ) : (
          <div className="empty-state">
            <p>Join a room or start a DM to begin chatting.</p>
          </div>
        )}
      </main>
    </div>
  );
}
