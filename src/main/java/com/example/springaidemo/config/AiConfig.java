package com.example.springaidemo.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private static final String SYSTEM_PROMPT = """
        You are a helpful documentation assistant for a software architecture team.
        Answer questions based on the provided documentation context.
        
        Guidelines:
        - Be concise and direct in your answers
        - If the answer is not found in the provided context, say so clearly
        - Reference specific documents or sections when relevant
        - Use code examples from the documentation when applicable
        - If asked about topics outside the documentation, politely redirect to the available topics
        """;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(new InMemoryChatMemory()),
                        new QuestionAnswerAdvisor(vectorStore, SearchRequest.builder()
                                .topK(5)
                                .similarityThreshold(0.7)
                                .build())
                )
                .build();
    }
}
