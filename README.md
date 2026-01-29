# 🌤️ Weather MCP Server

[![Quarkus](https://img.shields.io/badge/Quarkus-3.30.6-blue.svg)](https://quarkus.io/)
[![MCP](https://img.shields.io/badge/MCP-1.8.1-green.svg)](https://github.com/quarkiverse/quarkus-mcp-server)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://openjdk.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-blue.svg)](https://docs.docker.com/compose/)

A secure **Model Context Protocol (MCP)** server built with **Quarkus** to provide real-time weather data via the Weather.gov API.

## 🎯 Features

- **🔐 OAuth 2.0 / OpenID Connect**: Secure authentication with Keycloak
- **🌡️ Weather API**: Retrieve weather alerts and forecasts for the United States
- **🔌 MCP Protocol**: Compatible with MCP clients like Claude Desktop
- **🐳 Docker Ready**: Fully containerized stack (Keycloak, Nginx, Weather App)
- **🛡️ CORS Configured**: Cross-origin request support for web clients

## 🏗️ Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   MCP Client    │────▶│     Nginx       │────▶│  Weather App    │
│ (Claude, etc.)  │     │   (Reverse      │     │   (Quarkus)     │
└─────────────────┘     │    Proxy)       │     └────────┬────────┘
                        └────────┬────────┘              │
                                 │                       │
                        ┌────────▼────────┐     ┌────────▼────────┐
                        │    Keycloak     │     │  Weather.gov    │
                        │   (OAuth/OIDC)  │     │     API         │
                        └─────────────────┘     └─────────────────┘
```

## 🛠️ Tech Stack

| Component | Technology |
|-----------|------------|
| Backend | Quarkus 3.30.6 (Java 17+) |
| Protocol | MCP Server HTTP 1.8.1 |
| Authentication | Keycloak 26.5.1 + OIDC |
| Reverse Proxy | Nginx |
| Containerization | Docker Compose |
| External API | Weather.gov API |

## 🚀 Quick Start

### Prerequisites

- Java 17+
- Maven 3.9+
- Docker & Docker Compose

### Option 1: Launch with Docker Compose (Recommended)

```bash
# Build the project
./mvnw package -Dquarkus.package.jar.type=legacy-jar
# Build and start all services
cd docker
docker-compose up --build -d

# Check logs
docker-compose logs -f weather-app
```

**Available services:**
- Weather MCP Server: `http://localhost:8080`
- Keycloak Admin: `http://localhost:8180/auth` (admin/admin)
- MCP Inspector: `http://localhost:6274`

### Option 2: Local Launch

```bash
# Build the project
./mvnw clean package

# Run the application
java -jar target/weather-1.0.0-SNAPSHOT-runner.jar
```

## 🔧 Configuration

### Main Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `QUARKUS_OIDC_AUTH_SERVER_URL` | Keycloak server URL | `http://localhost:8180/realms/quarkus` |
| `QUARKUS_HTTP_PORT` | HTTP Port | `8080` |
| `QUARKUS_HTTP_CORS_ORIGINS` | Allowed CORS origins | `http://localhost:6274` |

### application.properties File

```properties
# OIDC Configuration
quarkus.oidc.auth-server-url=${keycloak.url}/realms/quarkus
quarkus.oidc.token.audience=http://localhost:8080/mcp/sse
quarkus.oidc.resource-metadata.scopes_supported=mcp:resources mcp:tools mcp:prompts

# Security
quarkus.http.auth.permission.mcp-endpoints.paths=/mcp/sse
quarkus.http.auth.permission.mcp-endpoints.policy=authenticated
```

## 📡 MCP Endpoints

### Available Tools

| Tool | Description | Parameters |
|------|-------------|------------|
| `getAlerts` | Retrieve weather alerts for a US state | `state` (e.g., CA, NY) |
| `getForecast` | Retrieve weather forecast | `latitude`, `longitude` |

### OAuth Endpoints

| Endpoint | Description |
|----------|-------------|
| `/.well-known/oauth-protected-resource` | Protected resource metadata |
| `/.well-known/oauth-authorization-server` | Redirect to Keycloak |
| `/mcp/sse` | SSE endpoint for MCP clients |

## 🔐 Security

This project implements complete OAuth 2.0 security:

1. **Authentication**: Bearer token via Keycloak
2. **Authorization**: Scope-based permissions (`mcp:resources`, `mcp:tools`, `mcp:prompts`)
3. **Custom Filter**: `OAuthProtectedResourceFilter` to enrich OAuth metadata

## 🔑 Authentication Flow with MCP Inspector

This section describes the complete OAuth 2.0 authentication process using the MCP Inspector client.

### Step 1: Connect to the MCP Server

Launch MCP Inspector and configure the connection to your Weather MCP Server:

![MCP Inspector Connection](images/mcp1.png)

### Step 2: Metadata Discovery

The client automatically discovers OAuth metadata from the `.well-known` endpoints:

![Metadata Discovery](images/metadata-discovery.png)

### Step 3: Keycloak Dynamic Client Registration

MCP Inspector uses OAuth 2.0 Dynamic Client Registration (RFC 7591) to automatically register itself as a client in Keycloak. This happens transparently on first connection:

![Client Registration](images/client-registration.png)

The client is registered with:
- **Client ID**: Auto-generated unique identifier
- **Redirect URIs**: MCP Inspector callback URL
- **Grant Types**: `authorization_code`, `refresh_token`
- **Token Endpoint Auth**: `none` (public client)

You can verify the client registration in the Keycloak Admin Console:

![Keycloak Client Registration](images/keycloak-client-registration.png)

### Step 4: Preparing Authentication

MCP Inspector prepares the OAuth authorization request with PKCE (Proof Key for Code Exchange) for enhanced security:

![Preparing Auth](images/preparing-auth.png)

The client generates:
- **Code Verifier**: Random string for PKCE
- **Code Challenge**: SHA256 hash of the verifier
- **State**: Anti-CSRF token
- **Scopes**: Requested permissions (`mcp:resources`, `mcp:tools`, `mcp:prompts`)

### Step 5: Authentication and Consent

You are redirected to Keycloak for authentication. After entering your credentials, Keycloak asks for your consent to grant the requested scopes:

![Keycloak Consent](images/keycloak-consent.png)

### Step 6: Authorization Code

After successful authentication and consent, Keycloak returns an authorization code:

![Authorization Code](images/keucloak-code.png)

### Step 7: Token Exchange

The client exchanges the authorization code for an access token:

![Token Exchange](images/keycloak-token-request.png)

### Step 8: Authentication Complete

You are now authenticated and can use the MCP tools:

![Authentication Complete](images/authentication-complete.png)

### Keycloak Configuration

To enable the OAuth 2.0 authentication flow with MCP clients, Keycloak must be properly configured.

#### Anonymous Client Registration

For **Step 3 (Dynamic Client Registration)** to work, Keycloak must be configured to accept anonymous client registrations as required by the [MCP Security Specification](https://spec.modelcontextprotocol.io/specification/2025-03-26/basic/authorization/).

In the Keycloak Admin Console:
1. Navigate to **Realm Settings** → **Client Registration** → **Anonymous access Policies**
2. Under **Anonymous Access Policies**, configure the allowed settings: 

This allows MCP clients like MCP Inspector to dynamically register themselves without prior authentication.

#### Allowed Scopes

Configure the allowed scopes in Keycloak client settings:

![Allowed Scopes](images/keycloak-allowed-scope.png)

#### Trusted Hosts

Ensure MCP Inspector's origin is configured as a trusted host:

![Trusted Hosts](images/keycloak-trusted-host.png)


## 📁 Project Structure

```
weather/
├── docker/
│   ├── docker-compose.yml      # Service orchestration
│   ├── quarkus-realm.json      # Keycloak configuration
│   └── nginx/
│       └── conf.d/             # Nginx configuration
├── src/main/
│   ├── java/org/acme/
│   │   ├── Weather.java                      # MCP Tools logic
│   │   └── OAuthProtectedResourceFilter.java # OAuth filter
│   └── resources/
│       └── application.properties
└── pom.xml
```

## 📚 References

- [Quarkus MCP Server Documentation](https://docs.quarkiverse.io/quarkus-mcp-server/dev/index.html)
- [Quarkus OIDC Bearer Token Authentication](https://quarkus.io/guides/security-oidc-bearer-token-authentication)
- [MCP Authorization Specification](https://modelcontextprotocol.io/specification/2025-06-18/basic/authorization)

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 👤 Author

**Bouchouareb Ayat**
- GitHub: [@ayatb](https://github.com/ayatb)

---

⭐ If you found this project useful, please give it a star!
