# Spring AI Overview

## What is Spring AI?

Spring AI is an application framework for AI engineering that applies familiar Spring ecosystem design principles—portability, modularity, and POJOs—to the AI domain. It addresses the fundamental challenge of AI integration: connecting your enterprise data and APIs with AI models.

---

## Core Components

### ChatClient API

The ChatClient provides a fluent API for communicating with AI chat models, idiomatically similar to WebClient and RestClient:

```java
String response = chatClient.prompt()
    .user("What is the capital of France?")
    .call()
    .content();
```

### Supported Model Providers

Spring AI supports all major AI model providers:
- **Anthropic** (Claude)
- **OpenAI** (GPT-4, GPT-3.5)
- **Google** (Gemini)
- **Amazon Bedrock**
- **Microsoft Azure OpenAI**
- **Ollama** (local models like Llama, Mistral)

### Structured Outputs

Map AI model output directly to POJOs:

```java
record CityInfo(String name, String country, int population) {}

CityInfo city = chatClient.prompt()
    .user("Tell me about Paris")
    .call()
    .entity(CityInfo.class);
```

---

## The Advisors Pattern

Advisors encapsulate recurring generative AI patterns and transform data sent to and from LLMs.

### Built-in Advisors

- **MessageChatMemoryAdvisor**: Maintains conversation history
- **QuestionAnswerAdvisor**: Implements RAG pattern
- **SimpleLoggerAdvisor**: Logs requests and responses

### How Advisors Work

Advisors act as middleware in the AI interaction pipeline:

```java
ChatClient client = builder
    .defaultAdvisors(
        new MessageChatMemoryAdvisor(chatMemory),
        new QuestionAnswerAdvisor(vectorStore)
    )
    .build();
```

---

## RAG: Retrieval-Augmented Generation

### The Problem

LLMs don't know your internal documentation, proprietary data, or recent information. They can hallucinate facts they don't actually know.

### The Solution

RAG augments the LLM's knowledge by:
1. Embedding documents into vectors
2. Storing vectors in a vector database
3. Retrieving relevant chunks based on query similarity
4. Injecting retrieved context into the prompt

### Document ETL Pipeline

Spring AI provides an ETL framework for document ingestion:

```java
// Load documents
MarkdownDocumentReader reader = new MarkdownDocumentReader(resource);
List<Document> documents = reader.get();

// Split into chunks
TokenTextSplitter splitter = new TokenTextSplitter();
List<Document> chunks = splitter.apply(documents);

// Store in vector database
vectorStore.add(chunks);
```

### Supported Document Types

- Markdown
- PDF
- HTML
- Text files
- And more via custom readers

---

## Vector Stores

### What is a Vector Store?

A vector store (or vector database) stores document embeddings—numerical representations of text that capture semantic meaning. Similar documents have similar vectors, enabling semantic search.

### Supported Vector Stores

Spring AI provides auto-configuration for:
- **Qdrant**
- **PostgreSQL/PGVector**
- **Redis**
- **Pinecone**
- **Milvus**
- **Chroma**
- **MongoDB Atlas**
- **Neo4j**
- **Weaviate**

### Basic Usage

```java
// Add documents
vectorStore.add(documents);

// Search
List<Document> results = vectorStore.similaritySearch(
    SearchRequest.builder()
        .query("What is authentication?")
        .topK(5)
        .build()
);
```

---

## Embeddings

### What are Embeddings?

Embeddings are dense vector representations of text. They convert words, sentences, or documents into numerical vectors where semantically similar content has similar vectors.

### Embedding Models

- **OpenAI**: text-embedding-ada-002, text-embedding-3-small
- **Ollama**: nomic-embed-text, all-minilm
- **Cohere**: embed-english-v3.0
- **HuggingFace**: Various sentence transformers

### Choosing an Embedding Model

Consider:
- **Dimension size**: Larger = more expressive but slower
- **Cost**: API calls vs local inference
- **Quality**: Benchmark performance on your domain
- **Consistency**: Use the same model for indexing and querying

---

## Production Considerations

### Observability

Spring AI integrates with Spring Boot Actuator for metrics and tracing:
- Token usage tracking
- Latency metrics
- Request/response logging

### Cost Management

- Monitor token consumption
- Implement caching for repeated queries
- Use smaller models for simpler tasks
- Set max token limits

### Error Handling

- Implement retries with exponential backoff
- Handle rate limits gracefully
- Provide fallback responses

### Security

- Validate and sanitize user inputs
- Guard against prompt injection
- Don't expose sensitive data in prompts
