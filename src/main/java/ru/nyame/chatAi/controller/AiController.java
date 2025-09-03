package ru.nyame.chatAi.controller;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;

@RestController
public class AiController {
    private final OllamaChatModel ollama;
    private final ChatMemory chatMemory;
    private final String chatId = UUID.randomUUID().toString();

    public AiController(OllamaChatModel ollama) {
        this.ollama = ollama;
        this.chatMemory = MessageWindowChatMemory.builder().maxMessages(100).build();
    }

    @GetMapping("/chat")
    public String ask(@RequestParam String prompt) {
        return ollama.call(prompt);
    }

    @GetMapping("/chat/stream")
    public Flux<String> askStream(@RequestParam String prompt) {
        UserMessage userMessage = new UserMessage(prompt);
        chatMemory.add(chatId, userMessage);
        Prompt messageWithHistory = new Prompt(chatMemory.get(chatId));

        Flux<String> response = ollama.stream(messageWithHistory).map(chunk -> chunk.getResult().getOutput().getText());
        response.collectList().subscribe(fullResponse -> {
            AssistantMessage message = new AssistantMessage(String.join("", fullResponse));
            chatMemory.add(chatId, message);
        });
        return response;
    }
}
