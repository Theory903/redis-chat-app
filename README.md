# 🗨️ Redis Chat App

A production-grade REST API for a real-time chat application built with **Spring Boot** and **Redis**.

## 🏗️ Architecture

```
┌──────────────────────────────────────────────────────────┐
│                    REST Controller                       │
│           /api/chatapp/chatrooms/*                       │
├──────────────────────────────────────────────────────────┤
│                    Service Layer                         │
│              ChatRoomService                             │
├──────────────────────────────────────────────────────────┤
│                    Redis Data Layer                      │
│  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌──────────────┐    │
│  │  Hash   │ │   Set   │ │  List   │ │   Pub/Sub    │    │
│  │ (rooms) │ │ (users) │ │ (msgs)  │ │  (realtime)  │    │
│  └─────────┘ └─────────┘ └─────────┘ └──────────────┘    │
└──────────────────────────────────────────────────────────┘
```

## 📦 Tech Stack

| Technology | Purpose |
|---|---|
| Spring Boot 4.0.3 | Application framework |
| Spring Data Redis | Redis integration |
| Redis | Primary data store + Pub/Sub |
| Lombok | Boilerplate reduction |
| Springdoc OpenAPI | Swagger UI documentation |
| JUnit 5 + Mockito | Testing |

## 🔑 Redis Key Design

| Key Pattern | Type | Purpose |
|---|---|---|
| `chatroom:{roomId}` | Hash | Room metadata (name, createdAt) |
| `chatroom:{roomId}:participants` | Set | Unique participants |
| `chatroom:{roomId}:messages` | List | Message history (chronological) |
| `chatroom:{roomId}:channel` | Pub/Sub | Real-time broadcast channel |

## 📡 API Documentation

### 1. Create Chat Room

```http
POST /api/chatapp/chatrooms
Content-Type: application/json

{ "roomName": "general" }
```

**Response (201)**:
```json
{
  "message": "Chat room 'general' created successfully.",
  "roomId": "general",
  "status": "success"
}
```

### 2. Join Chat Room

```http
POST /api/chatapp/chatrooms/{roomId}/join
Content-Type: application/json

{ "participant": "guest_user" }
```

**Response (200)**:
```json
{
  "message": "User 'guest_user' joined chat room 'general'.",
  "status": "success"
}
```

### 3. Send Message

```http
POST /api/chatapp/chatrooms/{roomId}/messages
Content-Type: application/json

{
  "participant": "guest_user",
  "message": "Hello, everyone!"
}
```

**Response (200)**:
```json
{
  "message": "Message sent successfully.",
  "status": "success"
}
```

### 4. Get Chat History

```http
GET /api/chatapp/chatrooms/{roomId}/messages?limit=10
```

**Response (200)**:
```json
{
  "messages": [
    {
      "participant": "guest_user",
      "message": "Hello, everyone!",
      "timestamp": "2024-01-01T10:00:00Z"
    }
  ]
}
```

### 5. Delete Chat Room (Optional)

```http
DELETE /api/chatapp/chatrooms/{roomId}
```

## 🚀 Getting Started

### Prerequisites

- Java 17+
- Redis server
- Docker (optional)

### 1. Start Redis

```bash
docker run -d -p 6379:6379 --name redis redis
```

### 2. Run the Application

```bash
./gradlew bootRun
```

The app starts at `http://localhost:8080`.

### 3. Swagger UI

Open `http://localhost:8080/swagger-ui.html` for interactive API docs.

### 4. Run Tests

```bash
./gradlew test
```

## 📁 Project Structure

```
src/main/java/com/freightfox/assignment/chat/
├── config/
│   ├── RedisConfig.java          # RedisTemplate + serializers
│   └── RedisPubSubConfig.java    # Pub/Sub listener container
├── controller/
│   └── ChatRoomController.java   # REST API endpoints
├── exception/
│   ├── ChatRoomNotFoundException.java
│   ├── DuplicateChatRoomException.java
│   └── GlobalExceptionHandler.java
├── model/
│   ├── ApiResponse.java
│   ├── ChatMessage.java
│   ├── CreateRoomRequest.java
│   ├── JoinRoomRequest.java
│   └── SendMessageRequest.java
├── service/
│   ├── ChatRoomService.java      # Business logic + Redis ops
│   └── RedisMessageSubscriber.java
└── RedisChatAppApplication.java

src/test/java/com/freightfox/assignment/chat/
├── controller/
│   └── ChatRoomControllerTest.java  # WebMvcTest integration tests
├── service/
│   └── ChatRoomServiceTest.java     # Unit tests with mocked Redis
└── RedisChatAppApplicationTests.java
```

## ⚠️ Error Handling

| Scenario | Status Code | Response |
|---|---|---|
| Duplicate room name | `409 Conflict` | Error message |
| Room not found | `404 Not Found` | Error message |
| Invalid input | `400 Bad Request` | Validation details |
| Server error | `500 Internal Server Error` | Error message |

## 📊 Redis Persistence (Optional)

Enable RDB + AOF in your Redis config for message persistence across restarts:

```conf
save 900 1
appendonly yes
appendfsync everysec
```
