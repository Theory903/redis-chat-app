package com.freightfox.assignment.chat.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.freightfox.assignment.chat.exception.ChatRoomNotFoundException;
import com.freightfox.assignment.chat.exception.DuplicateChatRoomException;
import com.freightfox.assignment.chat.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service layer for chat room operations.
 *
 * Redis key design:
 * chatroom:{roomId} → Hash (room metadata: name, createdAt)
 * chatroom:{roomId}:participants → Set (set of participant names)
 * chatroom:{roomId}:messages → List (chronological message history)
 * chatroom:{roomId}:channel → Pub/Sub channel name
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatRoomService {

    private static final String ROOM_KEY_PREFIX = "chatroom:";
    private static final String PARTICIPANTS_SUFFIX = ":participants";
    private static final String MESSAGES_SUFFIX = ":messages";
    private static final String CHANNEL_SUFFIX = ":channel";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    // ──────────────────────────────────────────────
    // Chat Room Operations
    // ──────────────────────────────────────────────

    /**
     * Create a new chat room. Stores metadata in a Redis Hash.
     */
    public void createChatRoom(String roomName) {
        String roomKey = ROOM_KEY_PREFIX + roomName;

        // Check for duplicate
        if (Boolean.TRUE.equals(redisTemplate.hasKey(roomKey))) {
            throw new DuplicateChatRoomException(roomName);
        }

        // Store room metadata as Hash
        Map<String, Object> metadata = Map.of(
                "name", roomName,
                "createdAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(roomKey, metadata);

        log.info("Chat room '{}' created successfully.", roomName);
    }

    /**
     * Add a participant to a chat room. Uses a Redis Set to ensure uniqueness.
     */
    public void joinChatRoom(String roomId, String participant) {
        validateRoomExists(roomId);

        String participantsKey = ROOM_KEY_PREFIX + roomId + PARTICIPANTS_SUFFIX;
        redisTemplate.opsForSet().add(participantsKey, participant);

        log.info("User '{}' joined chat room '{}'.", participant, roomId);
    }

    /**
     * Send a message to a chat room.
     * 1. Stores the message in a Redis List (RPUSH for chronological order).
     * 2. Publishes the message via Redis Pub/Sub for real-time delivery.
     */
    public void sendMessage(String roomId, String participant, String messageContent) {
        validateRoomExists(roomId);

        ChatMessage chatMessage = ChatMessage.builder()
                .participant(participant)
                .message(messageContent)
                .timestamp(Instant.now().toString())
                .build();

        // Store in Redis List
        String messagesKey = ROOM_KEY_PREFIX + roomId + MESSAGES_SUFFIX;
        try {
            String messageJson = objectMapper.writeValueAsString(chatMessage);
            redisTemplate.opsForList().rightPush(messagesKey, messageJson);

            // Publish via Pub/Sub
            String channel = ROOM_KEY_PREFIX + roomId + CHANNEL_SUFFIX;
            redisTemplate.convertAndSend(channel, messageJson);

            log.info("Message sent to room '{}' by '{}'.", roomId, participant);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize message", e);
        }
    }

    /**
     * Retrieve the last N messages from a chat room.
     * Uses LRANGE on the Redis List.
     */
    public List<ChatMessage> getMessages(String roomId, int limit) {
        validateRoomExists(roomId);

        String messagesKey = ROOM_KEY_PREFIX + roomId + MESSAGES_SUFFIX;
        Long size = redisTemplate.opsForList().size(messagesKey);

        if (size == null || size == 0) {
            return Collections.emptyList();
        }

        // Get last N messages: LRANGE key (size - limit) (size - 1)
        long start = Math.max(0, size - limit);
        List<Object> rawMessages = redisTemplate.opsForList().range(messagesKey, start, size - 1);

        if (rawMessages == null) {
            return Collections.emptyList();
        }

        return rawMessages.stream()
                .map(obj -> {
                    try {
                        return objectMapper.readValue(obj.toString(), ChatMessage.class);
                    } catch (JsonProcessingException e) {
                        log.error("Failed to deserialize message: {}", obj, e);
                        return null;
                    }
                })
                .filter(msg -> msg != null)
                .collect(Collectors.toList());
    }

    /**
     * Delete a chat room and all associated data.
     * Removes: metadata Hash, participants Set, messages List.
     */
    public void deleteChatRoom(String roomId) {
        validateRoomExists(roomId);

        String roomKey = ROOM_KEY_PREFIX + roomId;
        redisTemplate.delete(List.of(
                roomKey,
                roomKey + PARTICIPANTS_SUFFIX,
                roomKey + MESSAGES_SUFFIX));

        log.info("Chat room '{}' deleted.", roomId);
    }

    /**
     * Get all participants in a chat room.
     */
    public Set<Object> getParticipants(String roomId) {
        validateRoomExists(roomId);
        String participantsKey = ROOM_KEY_PREFIX + roomId + PARTICIPANTS_SUFFIX;
        return redisTemplate.opsForSet().members(participantsKey);
    }

    // ──────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────

    private void validateRoomExists(String roomId) {
        String roomKey = ROOM_KEY_PREFIX + roomId;
        if (Boolean.FALSE.equals(redisTemplate.hasKey(roomKey))) {
            throw new ChatRoomNotFoundException(roomId);
        }
    }
}
