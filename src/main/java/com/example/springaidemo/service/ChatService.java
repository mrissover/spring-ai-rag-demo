package com.example.springaidemo.service;

import com.example.springaidemo.model.ChatRequest;
import com.example.springaidemo.model.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public ChatService(ChatClient chatClient, VectorStore vectorStore) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
    }

    public ChatResponse chat(ChatRequest request) {
        log.info("Processing question: {}", request.question());

        // First, retrieve relevant documents for transparency
        List<Document> relevantDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(request.question())
                        .topK(5)
                        .similarityThreshold(0.7)
                        .build()
        );

        log.info("Found {} relevant document chunks", relevantDocs.size());

        // Get the chat response (RAG is handled by the QuestionAnswerAdvisor)
        String answer = chatClient.prompt()
                .user(request.question())
                .call()
                .content();

        // Extract source information for citation
        List<String> sources = relevantDocs.stream()
                .map(doc -> doc.getMetadata().getOrDefault("source", "Unknown").toString())
                .distinct()
                .collect(Collectors.toList());

        List<String> retrievedChunks = relevantDocs.stream()
                .map(Document::getText)
                .map(text -> text.length() > 200 ? text.substring(0, 200) + "..." : text)
                .collect(Collectors.toList());

        return new ChatResponse(answer, sources, retrievedChunks);
    }

    public List<Document> searchDocuments(String query, int topK) {
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .build()
        );
    }
}
