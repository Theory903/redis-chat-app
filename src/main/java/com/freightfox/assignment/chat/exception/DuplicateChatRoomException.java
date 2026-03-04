package com.freightfox.assignment.chat.exception;

/**
 * Thrown when attempting to create a chat room with a name that already exists.
 */
public class DuplicateChatRoomException extends RuntimeException {

    public DuplicateChatRoomException(String roomName) {
        super("Chat room '" + roomName + "' already exists.");
    }
}
