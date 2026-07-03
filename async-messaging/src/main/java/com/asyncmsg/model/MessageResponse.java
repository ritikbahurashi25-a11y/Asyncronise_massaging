package com.asyncmsg.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO returned to the client as the API response.
 * Decouples internal entity from the external API contract.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {

    private Long id;
    private String sender;
    private String recipient;
    private String content;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime deliveredAt;
    private String message; // informational message for client

    /**
     * Convenience factory - converts a Message entity to a response DTO.
     */
    public static MessageResponse from(Message msg) {
        return MessageResponse.builder()
                .id(msg.getId())
                .sender(msg.getSender())
                .recipient(msg.getRecipient())
                .content(msg.getContent())
                .status(msg.getStatus().name())
                .createdAt(msg.getCreatedAt())
                .deliveredAt(msg.getDeliveredAt())
                .build();
    }
}
