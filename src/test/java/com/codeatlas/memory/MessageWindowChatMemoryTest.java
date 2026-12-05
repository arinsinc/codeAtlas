package com.codeatlas.memory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

class MessageWindowChatMemoryTest {

    @Test
    void keepsOnlyTheMostRecentMessagesInWindow() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(4).build();

        for (int i = 1; i <= 6; i++) {
            memory.add("conv_1", List.of(new UserMessage("u" + i), new AssistantMessage("a" + i)));
        }

        List<Message> messages = memory.get("conv_1");

        assertThat(messages).hasSize(4);
        assertThat(messages.get(0).getText()).isEqualTo("u5");
        assertThat(messages.get(1).getText()).isEqualTo("a5");
        assertThat(messages.get(2).getText()).isEqualTo("u6");
        assertThat(messages.get(3).getText()).isEqualTo("a6");
    }

    @Test
    void isolatesConversationsById() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(10).build();

        memory.add("conv_a", List.of(new UserMessage("hello a")));
        memory.add("conv_b", List.of(new UserMessage("hello b")));

        assertThat(memory.get("conv_a")).hasSize(1);
        assertThat(memory.get("conv_a").get(0).getText()).isEqualTo("hello a");
        assertThat(memory.get("conv_b")).hasSize(1);
        assertThat(memory.get("conv_b").get(0).getText()).isEqualTo("hello b");
    }

    @Test
    void clearRemovesAllMessagesForAConversation() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(10).build();
        memory.add("conv_1", List.of(new UserMessage("hello")));

        memory.clear("conv_1");

        assertThat(memory.get("conv_1")).isEmpty();
    }
}
