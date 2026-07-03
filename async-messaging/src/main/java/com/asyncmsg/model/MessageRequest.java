package com.asyncmsg.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO used as the request body for sending a new message.
 * Validated by Spring's @Valid annotation in the controller.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageRequest {

    @NotBlank(message = "Sender is required")
    private String sender;

    @NotBlank(message = "Recipient is required")
    private String recipient;

    @NotBlank(message = "Content is required")
    private String content;
}
