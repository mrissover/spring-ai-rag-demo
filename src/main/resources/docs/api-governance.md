# API Design & Governance at Scale

## The Governance Challenge

When your organization has a handful of APIs, governance is almost invisible. A few developers know all the endpoints, naming is consistent because the same people built everything, and tribal knowledge fills in the gaps. But as your catalog scales—particularly past the 100-API mark—this informal approach collapses.

At enterprise scale, the absence of governance becomes a tax on every interaction. New developers take longer to onboard because there's no consistency to learn. Partner integrations become painful negotiations. And your own teams waste cycles debating decisions that should have been standardized years ago.

---

## API-First Development

API-first development inverts the traditional workflow. Instead of writing code and then documenting whatever API emerges, you design the API contract first—before any implementation exists. The contract becomes the product you're delivering to consumers. The implementation is just one way of fulfilling that contract.

### The Spec Is the Source of Truth

OpenAPI has become the de facto standard for describing RESTful APIs, while AsyncAPI serves a similar role for event-driven and message-based APIs. These specifications are machine-readable, which means they can drive documentation, code generation, testing, and validation.

When the spec is the source of truth, disagreements become resolvable. Does the endpoint accept this parameter? Check the spec. What's the response format for a 404? It's in the spec.

### Involve Consumers Before You Build

The best API designs emerge from collaboration between producers and consumers. Before locking in a contract, share drafts with the teams who will actually use the API. They'll catch usability issues you missed, request fields you didn't think to include, and push back on designs that would make their lives harder.

---

## Contract-First Code Generation

Once you have an OpenAPI specification, you can generate code from it—server-side stubs that define your API's interface, and client SDKs that consumers can use to call your API. This generation ensures that the code and the spec start in sync.

### Tools for Code Generation

- **OpenAPI Generator**: Community-driven successor to swagger-codegen, supporting dozens of languages and frameworks
- **Spring Cloud Contract**: Consumer-driven contract testing for microservices
- **Swagger Codegen**: Original code generation tool

### Keeping Implementations Honest

Generating code once isn't enough; you need ongoing validation that the implementation still matches the spec. Tools like Atlassian's swagger-request-validator can verify that actual API responses conform to your OpenAPI spec. If someone changes the implementation without updating the spec, the build fails.

---

## Versioning Strategies

### URI Versioning

URI versioning puts the version directly in the path: `/api/v1/users` versus `/api/v2/users`. This is the most visible and intuitive approach. Developers immediately see which version they're using.

The downside is rigidity. URI versioning encourages thinking in terms of big-bang version bumps rather than incremental evolution.

### Header Versioning

Header versioning uses HTTP headers to specify the desired version, keeping URLs clean. A client might send `Accept-Version: 2` or use a custom header like `X-API-Version: 2024-01-15`.

The trade-off is visibility. URLs no longer tell you which version you're using, which complicates debugging and logging.

### Semantic Versioning for APIs

Semantic versioning provides a framework: MAJOR.MINOR.PATCH. For APIs:
- **MAJOR**: Breaking changes
- **MINOR**: New features, backwards-compatible
- **PATCH**: Bug fixes that don't change the contract

---

## Deprecation Strategies

### The Philosophy: Never Break, Only Extend

The gold standard for API evolution is additive-only change: new endpoints, new optional fields, new operations—never removing or altering what already exists. This philosophy means existing clients continue working indefinitely.

### Deprecation Lifecycle

1. **Announce**: Document deprecation, include in API responses, notify known consumers
2. **Set sunset date**: Provide a clear timeline
3. **Honor sunset period**: Give consumers time to migrate (typically months)
4. **Remove (maybe)**: Many organizations never actually remove deprecated features

### Signaling Deprecation

- Documentation with migration guidance
- OpenAPI `deprecated: true` flag
- Response headers: `X-Deprecated: This endpoint will be removed on 2025-06-01`
- Logging deprecated endpoint usage

---

## Governance at Scale

### Style Guides and Linting

An API style guide codifies your organization's conventions: naming patterns, error response structures, pagination approaches, authentication schemes. Spectral is a popular open-source linter for OpenAPI specifications that can enforce these rules.

### API Review Boards

For significant API changes, a review by experienced API designers catches issues before they become entrenched. Keep reviews lightweight—a small group providing feedback within a day or two.

### Developer Portal

A developer portal centralizes your API offerings in one discoverable location. It should surface:
- API catalog with documentation
- Lifecycle information (stable, deprecated, experimental)
- Version history and changelogs
- Authentication instructions and example code
