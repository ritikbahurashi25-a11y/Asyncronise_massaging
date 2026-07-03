package com.asyncmsg.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Sender cannot be blank")
    @Column(nullable = false)
    private String sender;

    @NotBlank(message = "Recipient cannot be blank")
    @Column(nullable = false)
    private String recipient;

    @NotBlank(message = "Content cannot be blank")
    @Column(nullable = false, length = 2000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MessageStatus status = MessageStatus.PENDING;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    private LocalDateTime deliveredAt;

    public enum MessageStatus {
        PENDING,
        PROCESSING,
        DELIVERED,
        FAILED
    }
}