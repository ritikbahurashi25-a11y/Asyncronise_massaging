package com.asyncmsg.service;

import com.asyncmsg.model.Message;
import com.asyncmsg.model.MessageRequest;
import com.asyncmsg.model.MessageResponse;
import com.asyncmsg.repository.MessageRepository;
import com.asyncmsg.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final SseEmitterRegistry sseRegistry;

    // ----------------------------------------------------------------
    // CREATE
    // ----------------------------------------------------------------
    @Transactional
    public MessageResponse createMessage(MessageRequest request) {
        Message message = Message.builder()
                .sender(request.getSender())
                .recipient(request.getRecipient())
                .content(request.getContent())
                .status(Message.MessageStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        Message saved = messageRepository.save(message);
        System.out.println("[Service] Saved message #" + saved.getId());

        Long savedId = saved.getId();
        // Call async AFTER this transaction finishes
        processMessageAsync(savedId);

        MessageResponse response = MessageResponse.from(saved);
        response.setMessage("Message accepted! ID=" + savedId);
        return response;
    }

    // ----------------------------------------------------------------
    // ASYNC PROCESSOR — NO @Transactional here (intentional)
    // Each DB call below uses its own NEW transaction
    // ----------------------------------------------------------------
    @Async("messageTaskExecutor")
    public CompletableFuture<Void> processMessageAsync(Long messageId) {
        System.out.println("[Async] Started for message #" + messageId
                + " on thread: " + Thread.currentThread().getName());
        try {
            // Wait for parent transaction to fully commit
            Thread.sleep(1000);

            // STEP 1 — mark PROCESSING
            markProcessing(messageId);

            // STEP 2 — simulate work
            Thread.sleep(3000);

            // STEP 3 — mark DELIVERED
            markDelivered(messageId);

            System.out.println("[Async] SUCCESS — message #" + messageId + " is DELIVERED");

        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            System.err.println("[Async] Interrupted for message #" + messageId);
            safeMarkFailed(messageId);
        } catch (Exception e) {
            System.err.println("[Async] EXCEPTION for message #" + messageId
                    + " → " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            safeMarkFailed(messageId);
        }
        return CompletableFuture.completedFuture(null);
    }

    // ----------------------------------------------------------------
    // Each status update runs in its OWN brand-new transaction
    // Propagation.REQUIRES_NEW = always starts a fresh transaction
    // ----------------------------------------------------------------
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessing(Long messageId) {
        try {
            Optional<Message> opt = messageRepository.findById(messageId);
            if (opt.isPresent()) {
                Message msg = opt.get();
                msg.setStatus(Message.MessageStatus.PROCESSING);
                messageRepository.saveAndFlush(msg);
                System.out.println("[Async] Marked PROCESSING for #" + messageId);
            } else {
                System.err.println("[Async] Message #" + messageId + " not found for PROCESSING update");
            }
        } catch (Exception e) {
            System.err.println("[Async] markProcessing failed: " + e.getMessage());
            throw e;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markDelivered(Long messageId) {
        try {
            Optional<Message> opt = messageRepository.findById(messageId);
            if (opt.isPresent()) {
                Message msg = opt.get();
                msg.setStatus(Message.MessageStatus.DELIVERED);
                msg.setDeliveredAt(LocalDateTime.now());
                messageRepository.saveAndFlush(msg);
                System.out.println("[Async] Marked DELIVERED for #" + messageId);
                // SSE push — wrapped so errors here don't affect status
                try {
                    sseRegistry.pushToRecipient(msg.getRecipient(), MessageResponse.from(msg));
                } catch (Exception sseEx) {
                    System.err.println("[Async] SSE push failed (non-critical): " + sseEx.getMessage());
                }
            } else {
                System.err.println("[Async] Message #" + messageId + " not found for DELIVERED update");
            }
        } catch (Exception e) {
            System.err.println("[Async] markDelivered failed: " + e.getMessage());
            throw e;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void safeMarkFailed(Long messageId) {
        try {
            Optional<Message> opt = messageRepository.findById(messageId);
            if (opt.isPresent()) {
                Message msg = opt.get();
                msg.setStatus(Message.MessageStatus.FAILED);
                messageRepository.saveAndFlush(msg);
                System.out.println("[Async] Marked FAILED for #" + messageId);
            }
        } catch (Exception e) {
            System.err.println("[Async] safeMarkFailed also failed: " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // READ ALL
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<MessageResponse> getAllMessages() {
        return messageRepository.findAll()
                .stream()
                .map(MessageResponse::from)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // READ ONE / STATUS
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public MessageResponse getMessageStatus(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found: " + id));
        return MessageResponse.from(message);
    }

    // ----------------------------------------------------------------
    // READ INBOX
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<MessageResponse> getInbox(String recipient) {
        return messageRepository.findByRecipient(recipient)
                .stream()
                .map(MessageResponse::from)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // READ SENT
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<MessageResponse> getSent(String sender) {
        return messageRepository.findBySender(sender)
                .stream()
                .map(MessageResponse::from)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // RESEND
    // ----------------------------------------------------------------
    @Transactional
    public MessageResponse resendMessage(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found: " + id));

        message.setStatus(Message.MessageStatus.PENDING);
        message.setDeliveredAt(null);
        messageRepository.saveAndFlush(message);
        processMessageAsync(id);

        MessageResponse response = MessageResponse.from(message);
        response.setMessage("Message #" + id + " queued for resend.");
        return response;
    }

    // ----------------------------------------------------------------
    // DELETE
    // ----------------------------------------------------------------
    @Transactional
    public void deleteMessage(Long id) {
        if (!messageRepository.existsById(id)) {
            throw new RuntimeException("Message not found: " + id);
        }
        messageRepository.deleteById(id);
        System.out.println("[Service] Deleted message #" + id);
    }
}