import { useEffect, useRef } from 'react';

export default function MessageList({ messages, currentUser }) {
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  if (!messages?.length) {
    return <div className="message-list empty">No messages yet. Say hello!</div>;
  }

  return (
    <div className="message-list">
      {messages.map((msg, i) => {
        const isOwn = msg.sender === currentUser;
        const isSystem = msg.type === 'JOIN' || msg.type === 'LEAVE';

        if (isSystem) {
          return (
            <div key={i} className="message system">
              <span>{msg.content}</span>
            </div>
          );
        }

        return (
          <div key={i} className={`message ${isOwn ? 'own' : 'other'}`}>
            {!isOwn && <span className="sender">{msg.sender}</span>}
            <div className="bubble">{msg.content}</div>
            <span className="time">
              {new Date(msg.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
            </span>
          </div>
        );
      })}
      <div ref={bottomRef} />
    </div>
  );
}
