# Spring AI Demo: RAG Documentation Assistant

A demonstration project showing how to build AI-powered applications with Spring AI. This project implements a RAG (Retrieval-Augmented Generation) documentation assistant that can answer questions about your architecture documentation.

## Features

- **RAG-powered Q&A**: Ask natural language questions about your documentation
- **Spring AI integration**: ChatClient, Advisors, and Vector Store abstractions
- **Multiple LLM providers**: Anthropic Claude (default) or Ollama (local)
- **Vector search**: Qdrant for semantic document retrieval
- **Conversation memory**: Maintains context across questions
- **Source citations**: Shows which documents were used to answer
- **Web UI**: Simple chat interface for demos
- **Docker Compose**: One command to run everything

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    Browser (Chat UI)                        │
└─────────────────────────┬───────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────────┐
│                 Spring Boot Application                      │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ ChatClient  │  │  Advisors   │  │ Document Ingestion  │  │
│  │             │  │ - Memory    │  │ - Markdown Reader   │  │
│  │             │  │ - RAG       │  │ - Text Splitter     │  │
│  └──────┬──────┘  └──────┬──────┘  └──────────┬──────────┘  │
└─────────┼────────────────┼────────────────────┼─────────────┘
          │                │                    │
          ▼                ▼                    ▼
   ┌─────────────┐  ┌─────────────┐      ┌─────────────┐
   │  Anthropic  │  │   Qdrant    │      │   Ollama    │
   │   Claude    │  │  (vectors)  │      │ (embeddings)│
   └─────────────┘  └─────────────┘      └─────────────┘
```

## Quick Start

### Prerequisites

- Docker and Docker Compose
- An Anthropic API key (for Claude) OR willingness to use Ollama locally

### Option 1: With Anthropic (Recommended for Demos)

```bash
# Clone the repository
git clone <your-repo-url>
cd spring-ai-demo

# Set your API key
export ANTHROPIC_API_KEY=your-api-key-here

# Start everything
docker compose up --build

# Open http://localhost:8080
```

### Option 2: Fully Local with Ollama

```bash
# No API key needed - runs everything locally
export SPRING_PROFILES_ACTIVE=ollama

docker compose up --build

# Note: First startup downloads ~4GB of models. Be patient.
# Open http://localhost:8080
```

## Usage

### Web Interface

Open http://localhost:8080 in your browser. You'll see a chat interface where you can ask questions like:

- "What is API-first development?"
- "Explain the BFF pattern"
- "How should I version my APIs?"
- "What's the difference between authentication and authorization?"

The "Retrieved Context" panel shows which document chunks were used to answer your question.

### REST API

```bash
# Ask a question
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the BFF pattern?"}'

# Re-ingest documents
curl -X POST http://localhost:8080/api/ingest

# Health check
curl http://localhost:8080/api/health
```

### Response Format

```json
{
  "answer": "The BFF (Backend-for-Frontend) pattern...",
  "sources": ["authentication-patterns.md"],
  "retrievedChunks": [
    "The BFF pattern moves token handling to a thin server-side component..."
  ]
}
```

## Project Structure

```
spring-ai-demo/
├── docker-compose.yml          # Full stack deployment
├── Dockerfile                  # Multi-stage build
├── pom.xml                     # Maven dependencies
├── src/main/
│   ├── java/.../
│   │   ├── SpringAiDemoApplication.java
│   │   ├── config/
│   │   │   └── AiConfig.java           # ChatClient & Advisors setup
│   │   ├── controller/
│   │   │   └── ChatController.java     # REST & web endpoints
│   │   ├── service/
│   │   │   ├── ChatService.java        # RAG orchestration
│   │   │   └── DocumentIngestionService.java
│   │   └── model/
│   │       ├── ChatRequest.java
│   │       └── ChatResponse.java
│   └── resources/
│       ├── application.yml             # Main configuration
│       ├── application-ollama.yml      # Local LLM profile
│       ├── docs/                        # Sample documentation
│       │   ├── api-governance.md
│       │   ├── authentication-patterns.md
│       │   └── spring-ai-overview.md
│       └── templates/
│           └── chat.html               # Thymeleaf UI
```

## Configuration

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `ANTHROPIC_API_KEY` | Anthropic API key for Claude | Required unless using Ollama |
| `SPRING_PROFILES_ACTIVE` | Set to `ollama` for local LLM | (empty = use Anthropic) |
| `OLLAMA_BASE_URL` | Ollama server URL | http://localhost:11434 |
| `QDRANT_HOST` | Qdrant server hostname | localhost |
| `QDRANT_PORT` | Qdrant gRPC port | 6334 |
| `DOCS_PATH` | Path to documentation files | classpath:docs/*.md |
| `AUTO_INGEST` | Auto-ingest docs on startup | true |

### Using Your Own Documents

1. Add markdown files to `src/main/resources/docs/`
2. Or mount a volume in docker-compose.yml:
   ```yaml
   app:
     volumes:
       - ./my-docs:/app/docs
     environment:
       - DOCS_PATH=file:/app/docs/*.md
   ```
3. Restart or call `POST /api/ingest`

## Key Concepts Demonstrated

### 1. ChatClient API

```java
String response = chatClient.prompt()
    .user(question)
    .call()
    .content();
```

### 2. Advisors Pattern

```java
ChatClient client = builder
    .defaultAdvisors(
        new MessageChatMemoryAdvisor(memory),
        new QuestionAnswerAdvisor(vectorStore)
    )
    .build();
```

### 3. Document Ingestion (Idempotent)

```java
// Each chunk gets a deterministic ID based on source + content hash
String contentHash = DigestUtils.sha256Hex(filename + ":" + content);
Document chunk = new Document(contentHash, content, metadata);

// Restart the app 100 times - still only one copy of each chunk
vectorStore.add(chunks);  // upserts by ID
```

**Why this matters:** Without content-based IDs, every restart would add duplicate chunks to the vector store. With this approach, same content = same ID = upsert (overwrite), making ingestion safe to run repeatedly.

### 4. Provider Portability

Switch from Anthropic to Ollama with one environment variable—same code, different backend.

## Development

### Running Locally (without Docker)

```bash
# Start Qdrant
docker run -p 6333:6333 -p 6334:6334 qdrant/qdrant

# Start Ollama (for embeddings)
ollama serve
ollama pull nomic-embed-text

# Run the app
export ANTHROPIC_API_KEY=your-key
./mvnw spring-boot:run
```

### Running Tests

```bash
./mvnw test
```

## Troubleshooting

### "Connection refused" to Qdrant
- Ensure Qdrant is running: `docker ps | grep qdrant`
- Check the port mapping (6334 for gRPC)

### Slow responses with Ollama
- Local LLM inference is CPU-intensive
- GPU support dramatically improves performance (see docker-compose.yml comments)
- Consider using Anthropic for demos

### "No documents found"
- Check `DOCS_PATH` configuration
- Verify markdown files exist in the expected location
- Call `POST /api/ingest` to re-trigger ingestion

### Models not loading in Ollama
- First startup downloads ~4GB of models
- Check Ollama logs: `docker compose logs ollama`
- Ensure sufficient disk space

## Resources

- [Spring AI Documentation](https://docs.spring.io/spring-ai/reference/)
- [Qdrant Documentation](https://qdrant.tech/documentation/)
- [Ollama](https://ollama.ai/)
- [Anthropic API](https://docs.anthropic.com/)

## License

MIT License - See LICENSE file for details.
