package com.freightfox.assignment.chat.controller;

import com.freightfox.assignment.chat.model.*;
import com.freightfox.assignment.chat.service.ChatRoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for chat room operations.
 * Base path: /api/chatapp/chatrooms
 */
@RestController
@RequestMapping("/api/chatapp/chatrooms")
@RequiredArgsConstructor
@Tag(name = "Chat Rooms", description = "APIs for managing chat rooms and messages")
public class ChatRoomController {

    private final ChatRoomService chatRoomService;

    /**
     * POST /api/chatapp/chatrooms
     * Create a new chat room.
     */
    @PostMapping
    @Operation(summary = "Create a new chat room", description = "Creates a chat room with a unique name")
    public ResponseEntity<ApiResponse> createChatRoom(@Valid @RequestBody CreateRoomRequest request) {
        chatRoomService.createChatRoom(request.getRoomName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.builder()
                        .message("Chat room '" + request.getRoomName() + "' created successfully.")
                        .roomId(request.getRoomName())
                        .status("success")
                        .build());
    }

    /**
     * POST /api/chatapp/chatrooms/{roomId}/join
     * Join an existing chat room.
     */
    @PostMapping("/{roomId}/join")
    @Operation(summary = "Join a chat room", description = "Adds a participant to an existing chat room")
    public ResponseEntity<ApiResponse> joinChatRoom(
            @PathVariable String roomId,
            @Valid @RequestBody JoinRoomRequest request) {

        chatRoomService.joinChatRoom(roomId, request.getParticipant());

        return ResponseEntity.ok(ApiResponse.builder()
                .message("User '" + request.getParticipant() + "' joined chat room '" + roomId + "'.")
                .status("success")
                .build());
    }

    /**
     * POST /api/chatapp/chatrooms/{roomId}/messages
     * Send a message to a chat room.
     */
    @PostMapping("/{roomId}/messages")
    @Operation(summary = "Send a message", description = "Sends a message to a chat room and broadcasts via Pub/Sub")
    public ResponseEntity<ApiResponse> sendMessage(
            @PathVariable String roomId,
            @Valid @RequestBody SendMessageRequest request) {

        chatRoomService.sendMessage(roomId, request.getParticipant(), request.getMessage());

        return ResponseEntity.ok(ApiResponse.builder()
                .message("Message sent successfully.")
                .status("success")
                .build());
    }

    /**
     * GET /api/chatapp/chatrooms/{roomId}/messages?limit=N
     * Retrieve chat history for a room.
     */
    @GetMapping("/{roomId}/messages")
    @Operation(summary = "Get chat history", description = "Retrieves the last N messages from a chat room")
    public ResponseEntity<Map<String, Object>> getMessages(
            @PathVariable String roomId,
            @Parameter(description = "Number of recent messages to retrieve") @RequestParam(defaultValue = "50") int limit) {

        List<ChatMessage> messages = chatRoomService.getMessages(roomId, limit);

        return ResponseEntity.ok(Map.of("messages", messages));
    }

    /**
     * DELETE /api/chatapp/chatrooms/{roomId}
     * Delete a chat room and all its data (optional feature).
     */
    @DeleteMapping("/{roomId}")
    @Operation(summary = "Delete a chat room", description = "Removes a chat room and all associated data")
    public ResponseEntity<ApiResponse> deleteChatRoom(@PathVariable String roomId) {
        chatRoomService.deleteChatRoom(roomId);

        return ResponseEntity.ok(ApiResponse.builder()
                .message("Chat room '" + roomId + "' deleted successfully.")
                .status("success")
                .build());
    }
}
