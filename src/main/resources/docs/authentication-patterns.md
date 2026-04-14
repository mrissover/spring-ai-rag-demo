# Authentication Patterns with Spring Security and OIDC

## Authentication vs Authorization

These two concepts are frequently confused, but keeping them distinct is essential for good architecture.

### Authentication: Who Are You?

Authentication answers a single question: who is this? When a user logs in with a username and password, when a service presents a client certificate, when a mobile app sends a biometric confirmation—these are all authentication events. The system is establishing identity.

Authentication is fundamentally about trust establishment. You trust that the password was only known to the legitimate user. You trust that the certificate was issued by a trusted authority.

### Authorization: What Can You Do?

Authorization answers a different question: now that we know who you are, what are you allowed to do? A user might be authenticated as "alice@example.com" but that doesn't mean Alice can access every resource in the system.

Authorization happens after authentication—you can't decide what someone is allowed to do until you know who they are.

### The Airport Analogy

The airport security process illustrates the distinction perfectly:

- **TSA Checkpoint (Authentication)**: Show your ID to prove who you are
- **Boarding Gate (Authorization)**: Show your boarding pass to prove you can board this specific flight

The gate agent doesn't re-verify your identity; they trust the authentication that already happened. They only check authorization.

---

## OAuth 2.0 and OpenID Connect

### OAuth 2.0: Authorization Framework

OAuth 2.0 is an authorization framework that allows a user to grant a third-party application limited access to their resources without sharing their credentials. The key insight is that OAuth 2.0 issues access tokens that represent granted permissions, not user identity.

### OpenID Connect: Identity Layer

OpenID Connect (OIDC) extends OAuth 2.0 to provide actual authentication. While OAuth 2.0 gives you an access token representing permissions, OIDC adds an ID token representing identity containing claims about the authenticated user.

### The Three Tokens

1. **ID Token**: For the client application. Contains identity claims (sub, email, name). NOT sent to resource servers.

2. **Access Token**: For resource servers. Authorizes API access. Short-lived (minutes to hours). Sent as Bearer token.

3. **Refresh Token**: For obtaining new access tokens. Longer-lived and more sensitive. Can be revoked to terminate sessions.

### Common Flows

- **Authorization Code with PKCE**: Standard for interactive user authentication in web and mobile applications
- **Client Credentials**: For service-to-service authentication where no user is involved

---

## Spring Security Configuration

### Basic Resource Server Setup

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://login.microsoftonline.com/{tenant}/v2.0
```

Spring Security automatically fetches the OIDC discovery document and JWKS for signature validation.

### JWT Validation Checklist

Every token must be validated for:
- **Signature**: Confirms token was issued by trusted authorization server
- **Issuer (iss)**: Matches expected identity provider
- **Audience (aud)**: Includes your application's identifier
- **Expiration (exp)**: Is in the future

### Mapping Claims to Authorities

Customize claim-to-authority mapping with a `JwtAuthenticationConverter` bean. Extract roles from wherever your identity provider puts them—`roles` array, `resource_access.your-app.roles`, or custom claims.

---

## The BFF Pattern

### The Problem with Tokens in the Browser

Single-page applications (SPAs) run entirely in the browser as JavaScript. Any tokens stored there are vulnerable to XSS attacks, malicious scripts, and supply chain compromises. localStorage and sessionStorage are accessible to any JavaScript running on the page.

### Backend-for-Frontend Solution

The BFF pattern moves token handling to a thin server-side component:

1. The SPA never sees tokens directly
2. The BFF maintains a session with the browser via HttpOnly cookie
3. The BFF holds OAuth tokens server-side
4. When the SPA calls APIs, the BFF attaches tokens and proxies requests

### Security Benefits

- HttpOnly cookies are not accessible to JavaScript
- XSS attacks cannot steal tokens (they're not in the browser)
- Attackers can't exfiltrate credentials for later use

### Architecture Flow

```
Browser (SPA) --[Cookie]--> BFF --[Bearer Token]--> Resource Servers
                            |
                            +--> Identity Provider (OIDC)
```

---

## Token Exchange

### The Problem

In microservices, a request often traverses multiple services. The originating user token might not be appropriate for all downstream calls—it might be too broad or violate least-privilege principles.

### RFC 8693 Token Exchange

Token exchange allows a service to trade one token for another:

1. Service A receives user's access token
2. Service A exchanges it at authorization server
3. Receives new token scoped specifically for calling Service B

### Benefits

- Narrower permissions (least privilege)
- Shorter lifetime for downstream tokens
- Audit trail at the authorization server
- Clean pattern for propagating identity across service boundaries

---

## Role-Based Access Control (RBAC)

### RBAC Fundamentals

Users are assigned to roles (Admin, Editor, Viewer). Roles are granted permissions (create:article, edit:article). This indirection simplifies administration.

### Roles in Tokens

Identity providers include role information in tokens:
- **Microsoft Entra ID**: App Roles in `roles` claim
- **Keycloak**: `realm_access.roles` or `resource_access.{client}.roles`
- **Custom**: Any claim you define

### Spring Security Method-Level Security

```java
@PreAuthorize("hasRole('ADMIN')")
public void deleteUser(Long id) { ... }

@PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
public User getUser(String userId) { ... }
```

### When RBAC Isn't Enough

Consider Attribute-Based Access Control (ABAC) with policy engines like Open Policy Agent (OPA) or AWS Cedar when authorization depends on:
- Attributes of the resource
- Relationships between users and data
- Environmental context
