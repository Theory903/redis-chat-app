package com.freightfox.assignment.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.freightfox.assignment.chat.exception.ChatRoomNotFoundException;
import com.freightfox.assignment.chat.exception.DuplicateChatRoomException;
import com.freightfox.assignment.chat.model.ChatMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.*;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatRoomServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private SetOperations<String, Object> setOperations;

    @Mock
    private ListOperations<String, Object> listOperations;

    private ChatRoomService chatRoomService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        chatRoomService = new ChatRoomService(redisTemplate, objectMapper);
        lenient().when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
        lenient().when(redisTemplate.opsForList()).thenReturn(listOperations);
    }

    // ──────────────────────────────────────────────
    // Test Case 1: Create and Join Chat Room
    // ──────────────────────────────────────────────

    @Nested
    @DisplayName("Create Chat Room")
    class CreateChatRoomTests {

        @Test
        @DisplayName("should create a new chat room successfully")
        void createChatRoom_success() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(false);

            chatRoomService.createChatRoom("general");

            verify(hashOperations).putAll(eq("chatroom:general"), anyMap());
        }

        @Test
        @DisplayName("should throw DuplicateChatRoomException for existing room")
        void createChatRoom_duplicate() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);

            assertThatThrownBy(() -> chatRoomService.createChatRoom("general"))
                    .isInstanceOf(DuplicateChatRoomException.class)
                    .hasMessageContaining("general");
        }
    }

    @Nested
    @DisplayName("Join Chat Room")
    class JoinChatRoomTests {

        @Test
        @DisplayName("should add participant to chat room")
        void joinChatRoom_success() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);

            chatRoomService.joinChatRoom("general", "guest_user");

            verify(setOperations).add("chatroom:general:participants", "guest_user");
        }

        @Test
        @DisplayName("should throw ChatRoomNotFoundException for non-existent room")
        void joinChatRoom_roomNotFound() {
            when(redisTemplate.hasKey("chatroom:unknown")).thenReturn(false);

            assertThatThrownBy(() -> chatRoomService.joinChatRoom("unknown", "guest_user"))
                    .isInstanceOf(ChatRoomNotFoundException.class)
                    .hasMessageContaining("unknown");
        }
    }

    // ──────────────────────────────────────────────
    // Test Case 2: Send and Retrieve Messages
    // ──────────────────────────────────────────────

    @Nested
    @DisplayName("Send Message")
    class SendMessageTests {

        @Test
        @DisplayName("should store message and publish via Pub/Sub")
        void sendMessage_success() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);

            chatRoomService.sendMessage("general", "guest_user", "Hello, everyone!");

            verify(listOperations).rightPush(eq("chatroom:general:messages"), anyString());
            verify(redisTemplate).convertAndSend(eq("chatroom:general:channel"), anyString());
        }

        @Test
        @DisplayName("should throw ChatRoomNotFoundException for non-existent room")
        void sendMessage_roomNotFound() {
            when(redisTemplate.hasKey("chatroom:unknown")).thenReturn(false);

            assertThatThrownBy(() -> chatRoomService.sendMessage("unknown", "user", "Hello"))
                    .isInstanceOf(ChatRoomNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Retrieve Messages")
    class GetMessagesTests {

        @Test
        @DisplayName("should return last N messages in chronological order")
        void getMessages_success() throws Exception {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);
            when(listOperations.size("chatroom:general:messages")).thenReturn(2L);

            ChatMessage msg1 = ChatMessage.builder()
                    .participant("user1").message("Hello").timestamp("2024-01-01T10:00:00Z").build();
            ChatMessage msg2 = ChatMessage.builder()
                    .participant("user2").message("Hi").timestamp("2024-01-01T10:01:00Z").build();

            when(listOperations.range("chatroom:general:messages", 0, 1))
                    .thenReturn(List.of(
                            objectMapper.writeValueAsString(msg1),
                            objectMapper.writeValueAsString(msg2)));

            List<ChatMessage> messages = chatRoomService.getMessages("general", 10);

            assertThat(messages).hasSize(2);
            assertThat(messages.get(0).getParticipant()).isEqualTo("user1");
            assertThat(messages.get(1).getParticipant()).isEqualTo("user2");
        }

        @Test
        @DisplayName("should return empty list when no messages exist")
        void getMessages_empty() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);
            when(listOperations.size("chatroom:general:messages")).thenReturn(0L);

            List<ChatMessage> messages = chatRoomService.getMessages("general", 10);

            assertThat(messages).isEmpty();
        }
    }

    // ──────────────────────────────────────────────
    // Test Case 5: Chat Room Deletion
    // ──────────────────────────────────────────────

    @Nested
    @DisplayName("Delete Chat Room")
    class DeleteChatRoomTests {

        @Test
        @DisplayName("should remove all Redis keys for the room")
        void deleteChatRoom_success() {
            when(redisTemplate.hasKey("chatroom:general")).thenReturn(true);

            chatRoomService.deleteChatRoom("general");

            verify(redisTemplate).delete(List.of(
                    "chatroom:general",
                    "chatroom:general:participants",
                    "chatroom:general:messages"));
        }

        @Test
        @DisplayName("should throw ChatRoomNotFoundException for non-existent room")
        void deleteChatRoom_roomNotFound() {
            when(redisTemplate.hasKey("chatroom:unknown")).thenReturn(false);

            assertThatThrownBy(() -> chatRoomService.deleteChatRoom("unknown"))
                    .isInstanceOf(ChatRoomNotFoundException.class);
        }
    }
}
