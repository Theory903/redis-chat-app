package com.freightfox.assignment.chat.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.freightfox.assignment.chat.exception.ChatRoomNotFoundException;
import com.freightfox.assignment.chat.exception.DuplicateChatRoomException;
import com.freightfox.assignment.chat.exception.GlobalExceptionHandler;
import com.freightfox.assignment.chat.model.*;
import com.freightfox.assignment.chat.service.ChatRoomService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatRoomController.class)
@Import(GlobalExceptionHandler.class)
class ChatRoomControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private ChatRoomService chatRoomService;

        private final ObjectMapper objectMapper = new ObjectMapper();

        // ──── Create Chat Room ────

        @Test
        @DisplayName("POST /chatrooms - should create room and return 201")
        void createChatRoom_success() throws Exception {
                doNothing().when(chatRoomService).createChatRoom("general");

                mockMvc.perform(post("/api/chatapp/chatrooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new CreateRoomRequest("general"))))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.status").value("success"))
                                .andExpect(jsonPath("$.roomId").value("general"))
                                .andExpect(jsonPath("$.message").value("Chat room 'general' created successfully."));
        }

        @Test
        @DisplayName("POST /chatrooms - should return 409 for duplicate room")
        void createChatRoom_duplicate() throws Exception {
                doThrow(new DuplicateChatRoomException("general"))
                                .when(chatRoomService).createChatRoom("general");

                mockMvc.perform(post("/api/chatapp/chatrooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new CreateRoomRequest("general"))))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.status").value("error"));
        }

        @Test
        @DisplayName("POST /chatrooms - should return 400 for blank room name")
        void createChatRoom_validation() throws Exception {
                mockMvc.perform(post("/api/chatapp/chatrooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"roomName\": \"\"}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status").value("error"));
        }

        // ──── Join Chat Room ────

        @Test
        @DisplayName("POST /chatrooms/{roomId}/join - should join room and return 200")
        void joinChatRoom_success() throws Exception {
                doNothing().when(chatRoomService).joinChatRoom("general", "guest_user");

                mockMvc.perform(post("/api/chatapp/chatrooms/general/join")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new JoinRoomRequest("guest_user"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("success"))
                                .andExpect(jsonPath("$.message")
                                                .value("User 'guest_user' joined chat room 'general'."));
        }

        @Test
        @DisplayName("POST /chatrooms/{roomId}/join - should return 404 for non-existent room")
        void joinChatRoom_roomNotFound() throws Exception {
                doThrow(new ChatRoomNotFoundException("unknown"))
                                .when(chatRoomService).joinChatRoom(eq("unknown"), anyString());

                mockMvc.perform(post("/api/chatapp/chatrooms/unknown/join")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new JoinRoomRequest("user"))))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status").value("error"));
        }

        // ──── Send Message ────

        @Test
        @DisplayName("POST /chatrooms/{roomId}/messages - should send message and return 200")
        void sendMessage_success() throws Exception {
                doNothing().when(chatRoomService).sendMessage("general", "guest_user", "Hello, everyone!");

                mockMvc.perform(post("/api/chatapp/chatrooms/general/messages")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new SendMessageRequest("guest_user", "Hello, everyone!"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("success"))
                                .andExpect(jsonPath("$.message").value("Message sent successfully."));
        }

        @Test
        @DisplayName("POST /chatrooms/{roomId}/messages - should return 404 for non-existent room")
        void sendMessage_roomNotFound() throws Exception {
                doThrow(new ChatRoomNotFoundException("unknown"))
                                .when(chatRoomService).sendMessage(eq("unknown"), anyString(), anyString());

                mockMvc.perform(post("/api/chatapp/chatrooms/unknown/messages")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new SendMessageRequest("user", "Hello"))))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status").value("error"));
        }

        // ──── Get Messages ────

        @Test
        @DisplayName("GET /chatrooms/{roomId}/messages - should return messages")
        void getMessages_success() throws Exception {
                List<ChatMessage> messages = List.of(
                                ChatMessage.builder()
                                                .participant("guest_user")
                                                .message("Hello, everyone!")
                                                .timestamp("2024-01-01T10:00:00Z")
                                                .build());
                when(chatRoomService.getMessages("general", 10)).thenReturn(messages);

                mockMvc.perform(get("/api/chatapp/chatrooms/general/messages")
                                .param("limit", "10"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.messages[0].participant").value("guest_user"))
                                .andExpect(jsonPath("$.messages[0].message").value("Hello, everyone!"))
                                .andExpect(jsonPath("$.messages[0].timestamp").value("2024-01-01T10:00:00Z"));
        }

        // ──── Delete Chat Room ────

        @Test
        @DisplayName("DELETE /chatrooms/{roomId} - should delete room and return 200")
        void deleteChatRoom_success() throws Exception {
                doNothing().when(chatRoomService).deleteChatRoom("general");

                mockMvc.perform(delete("/api/chatapp/chatrooms/general"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("success"));
        }
}
