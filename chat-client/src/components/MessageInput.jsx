import { useState } from 'react';

export default function MessageInput({ onSend, disabled, placeholder }) {
  const [text, setText] = useState('');

  const submit = (e) => {
    e.preventDefault();
    const content = text.trim();
    if (content && !disabled) {
      onSend(content);
      setText('');
    }
  };

  return (
    <form className="message-input" onSubmit={submit}>
      <input
        value={text}
        onChange={e => setText(e.target.value)}
        placeholder={placeholder ?? 'Type a message…'}
        disabled={disabled}
        autoComplete="off"
      />
      <button type="submit" disabled={disabled || !text.trim()}>Send</button>
    </form>
  );
}
