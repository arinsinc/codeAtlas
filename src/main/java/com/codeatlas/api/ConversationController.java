package com.codeatlas.api;

import java.util.List;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.codeatlas.memory.dto.ConversationMessage;
import com.codeatlas.memory.dto.ConversationResponse;

/**
 * Phase 3: read and clear per-conversation chat memory.
 */
@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {

    private final ChatMemory chatMemory;

    public ConversationController(ChatMemory chatMemory) {
        this.chatMemory = chatMemory;
    }

    @GetMapping("/{id}")
    public ConversationResponse history(@PathVariable("id") String conversationId) {
        List<ConversationMessage> messages = chatMemory.get(conversationId).stream()
                .map(message -> new ConversationMessage(
                        message.getMessageType().getValue(), message.getText()))
                .toList();
        return new ConversationResponse(conversationId, messages);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> clear(@PathVariable("id") String conversationId) {
        chatMemory.clear(conversationId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
