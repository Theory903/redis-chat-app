package com.freightfox.assignment.chat.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for sending a message to a chat room.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendMessageRequest {

    @NotBlank(message = "Participant name must not be blank")
    private String participant;

    @NotBlank(message = "Message must not be blank")
    private String message;
}
