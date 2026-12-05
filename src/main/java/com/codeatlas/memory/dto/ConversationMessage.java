package com.codeatlas.memory.dto;

/**
 * A single message in a conversation history.
 *
 * @param role    {@code user}, {@code assistant}, {@code system}, or {@code tool}
 * @param content message text
 */
public record ConversationMessage(String role, String content) {
}
