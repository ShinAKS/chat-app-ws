import { useState } from 'react';

export default function LoginScreen({ onLogin }) {
  const [value, setValue] = useState('');

  const submit = (e) => {
    e.preventDefault();
    const name = value.trim();
    if (name) onLogin(name);
  };

  return (
    <div className="login-screen">
      <div className="login-card">
        <h1>ChatApp</h1>
        <p>Enter a username to start chatting</p>
        <form onSubmit={submit}>
          <input
            autoFocus
            value={value}
            onChange={e => setValue(e.target.value)}
            placeholder="Your username"
            maxLength={30}
          />
          <button type="submit" disabled={!value.trim()}>Join</button>
        </form>
      </div>
    </div>
  );
}
