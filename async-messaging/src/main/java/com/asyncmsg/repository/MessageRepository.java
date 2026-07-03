package com.asyncmsg.repository;

import com.asyncmsg.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA Repository for Message entity.
 * Provides CRUD + custom finder methods automatically.
 */
@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    // Find all messages for a specific recipient
    List<Message> findByRecipient(String recipient);

    // Find all messages from a specific sender
    List<Message> findBySender(String sender);

    // Find all messages with a given status
    List<Message> findByStatus(Message.MessageStatus status);

    // Find messages between sender and recipient
    List<Message> findBySenderAndRecipient(String sender, String recipient);
}
