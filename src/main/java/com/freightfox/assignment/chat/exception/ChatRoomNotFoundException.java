package com.freightfox.assignment.chat.exception;

/**
 * Thrown when an operation references a chat room that does not exist.
 */
public class ChatRoomNotFoundException extends RuntimeException {

    public ChatRoomNotFoundException(String roomId) {
        super("Chat room '" + roomId + "' not found.");
    }
}
