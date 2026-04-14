package com.example.springaidemo.model;

import java.util.List;

public record ChatResponse(
        String answer,
        List<String> sources,
        List<String> retrievedChunks
) {
}
