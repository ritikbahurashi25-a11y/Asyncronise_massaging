package com.asyncmsg;

import com.asyncmsg.model.MessageRequest;
import com.asyncmsg.model.MessageResponse;
import com.asyncmsg.service.MessageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for AsyncMessagingApplication.
 */
@SpringBootTest
class AsyncMessagingApplicationTests {

    @Autowired
    private MessageService messageService;

    @Test
    void contextLoads() {
        assertNotNull(messageService);
    }

    @Test
    void testSendAndRetrieveMessage() throws InterruptedException {
        // Send a message
        MessageRequest request = new MessageRequest("Alice", "Bob", "Hello Bob!");
        MessageResponse response = messageService.createMessage(request);

        assertNotNull(response.getId());
        assertEquals("PENDING", response.getStatus());
        assertEquals("Alice", response.getSender());
        assertEquals("Bob", response.getRecipient());

        // Wait for async processing (3 seconds + buffer)
        Thread.sleep(4500);

        // Check it was delivered
        MessageResponse status = messageService.getMessageStatus(response.getId());
        assertEquals("DELIVERED", status.getStatus());
        assertNotNull(status.getDeliveredAt());
    }

    @Test
    void testGetAllMessages() {
        messageService.createMessage(new MessageRequest("Carol", "Dave", "Hi Dave"));
        List<MessageResponse> all = messageService.getAllMessages();
        assertFalse(all.isEmpty());
    }

    @Test
    void testGetInbox() throws InterruptedException {
        messageService.createMessage(new MessageRequest("Eve", "Frank", "Message 1"));
        messageService.createMessage(new MessageRequest("Grace", "Frank", "Message 2"));
        Thread.sleep(4500);

        List<MessageResponse> inbox = messageService.getInbox("Frank");
        assertTrue(inbox.size() >= 2);
    }

    @Test
    void testDeleteMessage() {
        MessageRequest request = new MessageRequest("Henry", "Iris", "Delete me");
        MessageResponse created = messageService.createMessage(request);
        Long id = created.getId();

        messageService.deleteMessage(id);

        assertThrows(RuntimeException.class, () -> messageService.getMessageStatus(id));
    }
}
