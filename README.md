# Chat App

A full-stack real-time chat application built with **Spring Boot** (WebSocket/STOMP) and **React**.

## Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 3.2.5, Spring WebSocket (STOMP), Spring Data JPA |
| Database | PostgreSQL 16 |
| Frontend | React 19, Vite 8, `@stomp/stompjs`, `sockjs-client` |
| Infrastructure | Docker Compose |

---

## Running the App

**Prerequisites:** Docker Desktop running on your machine.

```bash
docker compose up --build
```

- Backend API + WebSocket: `http://localhost:8080`
- Frontend dev server: start separately with `cd chat-client && npm install && npm run dev` → `http://localhost:5173`

---

## Data Flow

### 1. User Login

```
Browser                     Spring Boot
  │                              │
  │── POST /api/users ──────────>│  upsert(userId) → users table
  │<── { userId } ───────────────│
  │                              │
  │── STOMP connect /ws ────────>│  SockJS handshake
  │── /app/chat.register ───────>│  upsert user in DB, store session in memory
```

The user is persisted in the DB on login and their STOMP session is tracked in-memory for the lifetime of the connection.

### 2. Joining a Room

```
Browser                     Spring Boot                  PostgreSQL
  │                              │                            │
  │── POST /api/chats/room ─────>│                            │
  │   { name, userId }           │── findByName(name) ───────>│
  │                              │<── ChatEntity ─────────────│
  │                              │── addParticipantIfAbsent() ─>│  insert chat_participants
  │<── { chatId, name, ... } ────│                            │
  │                              │
  │── GET /api/chats/{chatId}/messages?size=100 ─────────────>│
  │<── [ ...history, oldest first ] ─────────────────────────│
  │                              │
  │── STOMP /app/chat.join/{chatId} ───────────────────────>  │
  │                         broadcasts JOIN event to          │
  │                         /topic/room/{chatId}              │
```

The REST call happens before the STOMP subscription. This guarantees message history is loaded into state before any live messages arrive. The room is identified by a **UUID** (`chatId`) everywhere after this point — the human-readable name is only used for the initial lookup.

### 3. Sending a Message

```
Browser                    Spring Boot                   PostgreSQL
  │                             │                             │
  │── STOMP /app/chat.send/{chatId} ──────────────────────>  │
  │   { sender, content, roomId }                            │
  │                             │── messageService.save() ──>│  insert into messages
  │                             │<── MessageEntity ──────────│
  │                             │   (messageId, sentAt assigned)
  │                             │
  │                         broadcast to /topic/room/{chatId}
  │<── { type:CHAT, messageId, sender, content, timestamp } ─│
  │   (received by all subscribers including sender)
```

The message is persisted **before** being broadcast. The `messageId` and `sentAt` timestamp assigned by the DB are sent back to all subscribers, so every client has the canonical record.

### 4. New Joiner Seeing History

When a second user joins the same room by name, step 2 repeats. Their `POST /api/chats/room` finds the existing room (no duplicate created), adds them as a participant, and the subsequent `GET /api/chats/{chatId}/messages` returns all messages ever sent in that room — so they see the full backlog before the STOMP subscription is opened.

---

## Persistence Model

Four tables, managed by Hibernate (`ddl-auto: update`) — no migration files needed.

```
┌─────────────────────────────────────────────────────────────────┐
│  users                                                          │
│  ┌──────────────┬────────────┐                                  │
│  │ user_id (PK) │ created_at │                                  │
│  │   VARCHAR    │  TIMESTAMP │  ← userId = username (string)    │
│  └──────────────┴────────────┘                                  │
└─────────────────────────────────────────────────────────────────┘
         │ 1                                    │ 1
         │                                      │
         │ N                                    │ N
┌─────────────────────────┐          ┌──────────────────────────────────┐
│  chat_participants      │          │  messages                        │
│  ┌──────────┬───────────┴──┐       │  ┌────────────┬─────────┬──────┐ │
│  │ chat_id  │ participant_id│       │  │ message_id │ chat_id │...  │ │
│  │  (FK)    │    (FK)      │       │  │   (PK/UUID)│  (FK)   │     │ │
│  │          │              │       │  └────────────┴─────────┴──────┘ │
│  │ joined_at│              │       └──────────────────────────────────┘
│  └──────────┴──────────────┘                    │ N
         │ N                                      │
         │                                        │
         │ 1                                      │ 1
┌──────────────────────────────────────────────────────────────────┐
│  chats                                                           │
│  ┌─────────────┬──────┬────────────┐                             │
│  │  chat_id    │ name │ created_at │                             │
│  │ (PK/UUID)   │ TEXT │  TIMESTAMP │  ← name=NULL for DMs        │
│  └─────────────┴──────┴────────────┘                             │
└──────────────────────────────────────────────────────────────────┘
```

**Key design decisions:**

- `user_id` is the username string itself (no separate auto-increment ID). Usernames are unique by definition.
- `chat_participants` has a composite primary key `(chat_id, participant_id)` — duplicate joins are naturally prevented at the DB level.
- Named rooms (`chats.name IS NOT NULL`) and DMs (`chats.name IS NULL`) use the same table. A DM is simply a chat with exactly 2 participants and no name.
- `messages.message_id` is a UUID generated by the DB (`GenerationType.UUID`). The `sentAt` timestamp is set at insert time with `Instant.now()`.

---

## API Reference

### REST Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/users` | Upsert a user |
| `POST` | `/api/chats/room` | Join or create a named room, returns `chatId` |
| `POST` | `/api/chats/dm` | Find or create a 1-to-1 DM |
| `POST` | `/api/chats` | Create a group chat with specific participants |
| `GET` | `/api/chats` | List all chats for a user (`?userId=`) |
| `GET` | `/api/chats/{chatId}/messages` | Paginated message history (`?page=0&size=50`) |
| `GET` | `/api/chats/{chatId}/participants` | List participant usernames |

### STOMP Destinations

| Direction | Destination | Purpose |
|---|---|---|
| Client → Server | `/app/chat.register` | Register username on connect |
| Client → Server | `/app/chat.join/{chatId}` | Announce room join (broadcast JOIN event) |
| Client → Server | `/app/chat.send/{chatId}` | Send a message to a room |
| Client → Server | `/app/chat.private` | Send a direct message |
| Server → Client | `/topic/room/{chatId}` | Broadcast channel for a room |
| Server → Client | `/user/{username}/queue/messages` | Private message delivery |

---

## Frontend Component Map

```
App
├── LoginScreen          — username entry, calls POST /api/users
├── Sidebar
│   ├── Room list        — joinedRooms: [{ chatId, name }]
│   └── Join form        — calls joinRoom(name) in useChat
└── Chat panel
    ├── MessageList      — renders rooms[activeRoom].messages
    └── MessageInput     — calls sendToRoom(chatId, content)

useChat (hook)
├── STOMP client         — connects to /ws via SockJS
├── joinRoom(name)       — async: REST → history → STOMP subscribe
├── leaveRoom(chatId)    — STOMP unsubscribe, remove from state
├── sendToRoom(chatId)   — STOMP publish to /app/chat.send/{chatId}
└── sendPrivate(user)    — STOMP publish to /app/chat.private
```

The `rooms` state in `useChat` is the single source of truth for both the sidebar list and the message panel:

```js
rooms: {
  [chatId: UUID]: {
    name: string,       // display name shown in sidebar
    messages: [         // chronological, oldest first
      { type, sender, content, timestamp, messageId }
    ]
  }
}
```
