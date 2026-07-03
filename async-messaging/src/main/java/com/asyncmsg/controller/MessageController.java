package com.asyncmsg.controller;

import com.asyncmsg.model.MessageRequest;
import com.asyncmsg.model.MessageResponse;
import com.asyncmsg.service.MessageService;
import com.asyncmsg.sse.SseEmitterRegistry;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * MessageController - REST API for the async messaging system.
 *
 * Objective 2: Demonstrates GET, POST, PUT, DELETE HTTP methods.
 * Objective 3: Defines REST endpoints for the messaging system.
 * Objective 7: Provides SSE endpoint + polling endpoint for async responses.
 *
 * Base URL: http://localhost:8080/api/messages
 */
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final SseEmitterRegistry sseRegistry;

    // ----------------------------------------------------------------
    // POST /api/messages  →  Send a new message asynchronously
    // Returns 202 ACCEPTED immediately; processing happens in background
    // ----------------------------------------------------------------
    @PostMapping
    public ResponseEntity<MessageResponse> sendMessage(@Valid @RequestBody MessageRequest request) {
        MessageResponse response = messageService.createMessage(request);
        // 202 Accepted = request received, processing asynchronously
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    // ----------------------------------------------------------------
    // GET /api/messages  →  Retrieve all messages
    // ----------------------------------------------------------------
    @GetMapping
    public ResponseEntity<List<MessageResponse>> getAllMessages() {
        return ResponseEntity.ok(messageService.getAllMessages());
    }

    // ----------------------------------------------------------------
    // GET /api/messages/{id}  →  Get a specific message
    // ----------------------------------------------------------------
    @GetMapping("/{id}")
    public ResponseEntity<MessageResponse> getMessage(@PathVariable Long id) {
        return ResponseEntity.ok(messageService.getMessageStatus(id));
    }

    // ----------------------------------------------------------------
    // GET /api/messages/{id}/status  →  POLLING endpoint
    // Client polls this URL to check delivery status (Objective 7)
    // ----------------------------------------------------------------
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> getMessageStatus(@PathVariable Long id) {
        MessageResponse msg = messageService.getMessageStatus(id);
        Map<String, Object> statusInfo = Map.of(
                "messageId", msg.getId(),
                "status", msg.getStatus(),
                "createdAt", msg.getCreatedAt().toString(),
                "deliveredAt", msg.getDeliveredAt() != null ? msg.getDeliveredAt().toString() : "Not yet delivered",
                "hint", msg.getStatus().equals("DELIVERED")
                        ? "Message delivered!" : "Message still processing. Poll again."
        );
        return ResponseEntity.ok(statusInfo);
    }

    // ----------------------------------------------------------------
    // GET /api/messages/inbox/{recipient}  →  Get inbox for a recipient
    // ----------------------------------------------------------------
    @GetMapping("/inbox/{recipient}")
    public ResponseEntity<List<MessageResponse>> getInbox(@PathVariable String recipient) {
        return ResponseEntity.ok(messageService.getInbox(recipient));
    }

    // ----------------------------------------------------------------
    // GET /api/messages/sent/{sender}  →  Get sent messages
    // ----------------------------------------------------------------
    @GetMapping("/sent/{sender}")
    public ResponseEntity<List<MessageResponse>> getSent(@PathVariable String sender) {
        return ResponseEntity.ok(messageService.getSent(sender));
    }

    // ----------------------------------------------------------------
    // PUT /api/messages/{id}/resend  →  Resend a failed message
    // ----------------------------------------------------------------
    @PutMapping("/{id}/resend")
    public ResponseEntity<MessageResponse> resendMessage(@PathVariable Long id) {
        return ResponseEntity.accepted().body(messageService.resendMessage(id));
    }

    // ----------------------------------------------------------------
    // DELETE /api/messages/{id}  →  Delete a message
    // ----------------------------------------------------------------
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteMessage(@PathVariable Long id) {
        messageService.deleteMessage(id);
        return ResponseEntity.ok(Map.of("message", "Message #" + id + " deleted successfully."));
    }

    // ----------------------------------------------------------------
    // GET /api/messages/sse/{recipient}  →  SSE endpoint (Objective 7)
    // Client subscribes here; server pushes events when messages arrive.
    // MediaType.TEXT_EVENT_STREAM_VALUE is required for SSE.
    // ----------------------------------------------------------------
    @GetMapping(value = "/sse/{recipient}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToMessages(@PathVariable String recipient) {
        System.out.println("[SSE] Client subscribed for recipient: " + recipient);
        return sseRegistry.register(recipient);
    }

    // ----------------------------------------------------------------
    // GET /api/messages/sse/status  →  How many SSE connections are active
    // ----------------------------------------------------------------
    @GetMapping("/sse/status")
    public ResponseEntity<Map<String, Object>> getSseStatus() {
        return ResponseEntity.ok(Map.of(
                "activeSseConnections", sseRegistry.getTotalConnections(),
                "info", "Server-Sent Events are active and listening"
        ));
    }
}
