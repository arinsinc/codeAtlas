package com.codeatlas.memory.dto;

import java.util.List;

/**
 * A conversation's rolling message history.
 */
public record ConversationResponse(String conversationId, List<ConversationMessage> messages) {
}
