package com.example.springaidemo.service;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final VectorStore vectorStore;

    @Value("${app.docs.path:classpath:docs/*.md}")
    private String docsPath;

    @Value("${app.docs.auto-ingest:true}")
    private boolean autoIngest;

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (autoIngest) {
            log.info("Auto-ingesting documents from: {}", docsPath);
            ingestDocuments();
        }
    }

    public int ingestDocuments() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(docsPath);

            if (resources.length == 0) {
                log.warn("No documents found at path: {}", docsPath);
                return 0;
            }

            List<Document> allDocuments = new ArrayList<>();

            for (Resource resource : resources) {
                log.info("Processing document: {}", resource.getFilename());
                List<Document> docs = loadAndChunkDocument(resource);
                allDocuments.addAll(docs);
            }

            log.info("Adding {} document chunks to vector store (upsert by content hash)", allDocuments.size());
            vectorStore.add(allDocuments);

            log.info("Successfully ingested {} documents ({} chunks)", 
                    resources.length, allDocuments.size());

            return allDocuments.size();

        } catch (IOException e) {
            log.error("Failed to ingest documents", e);
            throw new RuntimeException("Document ingestion failed", e);
        }
    }

    private List<Document> loadAndChunkDocument(Resource resource) {
        MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)
                .withIncludeCodeBlock(true)
                .withIncludeBlockquote(true)
                .withAdditionalMetadata("source", resource.getFilename())
                .build();

        MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, config);
        List<Document> documents = reader.get();

        // Split into smaller chunks for better retrieval
        TokenTextSplitter splitter = new TokenTextSplitter(
                800,    // default chunk size in tokens
                350,    // min chunk size
                5,      // min characters per chunk
                100,    // max number of chunks
                true    // keep separators
        );

        List<Document> chunks = splitter.apply(documents);

        // Generate deterministic IDs based on source + content
        // This makes ingestion idempotent - same content = same ID = upsert not duplicate
        List<Document> chunksWithIds = new ArrayList<>();
        for (Document chunk : chunks) {
            String contentHash = DigestUtils.sha256Hex(
                    resource.getFilename() + ":" + chunk.getContent()
            );
            
            // Copy metadata and add our hash
            Map<String, Object> metadata = new HashMap<>(chunk.getMetadata());
            
            chunksWithIds.add(new Document(
                    contentHash,           // deterministic ID
                    chunk.getContent(),
                    metadata
            ));
        }

        log.debug("Created {} chunks with content-based IDs for {}", 
                chunksWithIds.size(), resource.getFilename());

        return chunksWithIds;
    }

    public void clearVectorStore() {
        log.info("Clearing vector store...");
        // Note: Qdrant doesn't have a built-in clear method through Spring AI
        // You would need to recreate the collection or delete by filter
        log.warn("Clear operation not fully implemented - recreate collection in Qdrant if needed");
    }
}
