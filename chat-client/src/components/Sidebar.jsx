import { useState } from 'react';

export default function Sidebar({
  username,
  connected,
  joinedRooms,   // [{chatId, name}]
  activeRoom,    // chatId UUID string
  onSelectRoom,
  onJoinRoom,
  onLeaveRoom,
  onSelectPrivate,
  privateActive,
}) {
  const [newRoom, setNewRoom] = useState('');
  const [dmUser, setDmUser] = useState('');

  const handleJoin = (e) => {
    e.preventDefault();
    const room = newRoom.trim();
    if (room) {
      onJoinRoom(room);
      setNewRoom('');
    }
  };

  const handleDm = (e) => {
    e.preventDefault();
    const user = dmUser.trim();
    if (user) {
      onSelectPrivate(user);
      setDmUser('');
    }
  };

  return (
    <aside className="sidebar">
      <div className="sidebar-header">
        <span className={`status-dot ${connected ? 'online' : 'offline'}`} />
        <strong>{username}</strong>
      </div>

      <section>
        <h3>Rooms</h3>
        <ul>
          {joinedRooms.map(({ chatId, name }) => (
            <li
              key={chatId}
              className={`room-item ${activeRoom === chatId && !privateActive ? 'active' : ''}`}
            >
              <span onClick={() => onSelectRoom(chatId)}>#{name}</span>
              <button className="leave-btn" onClick={() => onLeaveRoom(chatId)}>✕</button>
            </li>
          ))}
        </ul>
        <form onSubmit={handleJoin} className="join-form">
          <input
            value={newRoom}
            onChange={e => setNewRoom(e.target.value)}
            placeholder="Room name"
            maxLength={30}
          />
          <button type="submit" disabled={!newRoom.trim() || !connected}>Join</button>
        </form>
      </section>

      <section>
        <h3>Direct Messages</h3>
        <form onSubmit={handleDm} className="join-form">
          <input
            value={dmUser}
            onChange={e => setDmUser(e.target.value)}
            placeholder="Username"
            maxLength={30}
          />
          <button type="submit" disabled={!dmUser.trim() || !connected}>DM</button>
        </form>
      </section>
    </aside>
  );
}
