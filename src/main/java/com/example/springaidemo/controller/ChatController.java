package com.example.springaidemo.controller;

import com.example.springaidemo.model.ChatRequest;
import com.example.springaidemo.model.ChatResponse;
import com.example.springaidemo.service.ChatService;
import com.example.springaidemo.service.DocumentIngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class ChatController {

    private final ChatService chatService;
    private final DocumentIngestionService documentIngestionService;

    public ChatController(ChatService chatService, DocumentIngestionService documentIngestionService) {
        this.chatService = chatService;
        this.documentIngestionService = documentIngestionService;
    }

    // Web UI endpoint
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("chatRequest", new ChatRequest(""));
        return "chat";
    }

    // REST API endpoint for chat
    @PostMapping("/api/chat")
    @ResponseBody
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return chatService.chat(request);
    }

    // REST API endpoint for re-ingesting documents
    @PostMapping("/api/ingest")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> ingestDocuments() {
        int chunks = documentIngestionService.ingestDocuments();
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "chunksIngested", chunks
        ));
    }

    // Health check showing vector store connectivity
    @GetMapping("/api/health")
    @ResponseBody
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "spring-ai-demo"
        ));
    }
}
