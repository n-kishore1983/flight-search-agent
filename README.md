# Flight Search Agent

A Spring Boot AI agent that finds flights and exposes the capability to other agents over the
[Agent2Agent (A2A) protocol](https://a2a-protocol.org/) and to MCP clients over the
[Model Context Protocol](https://modelcontextprotocol.io/) (Streamable HTTP). Incoming natural-language A2A
requests are handled by a Spring AI `ChatClient` backed by OpenAI `gpt-4o`, which calls a `search_flights` tool
that queries Google Flights through [SerpAPI](https://serpapi.com/google-flights-api); the same `search_flights`
tool is also exposed directly over MCP.

It is one of the remote agents orchestrated by [a2a-client](https://github.com/n-kishore1983/a2a-client), alongside
[payment-agent](https://github.com/n-kishore1983/payment-agent).

## Design

```mermaid
flowchart LR
    Host[A2A client / host agent] -->|A2A JSON-RPC| Executor[DefaultAgentExecutor]
    Executor --> Chat[Spring AI ChatClient]
    Chat <-->|prompt and tool calls| OpenAI[OpenAI gpt-4o]
    Chat -->|search_flights| Tools[SearchTools]
    Tools -->|HTTPS| SerpAPI[SerpAPI Google Flights]
```

1. A host agent discovers this agent through its agent card at `/.well-known/agent-card.json`.
2. The host sends a text message over A2A JSON-RPC.
3. `DefaultAgentExecutor` passes the text to the `ChatClient`.
4. The model extracts origin, destination, dates and travel class, then calls `search_flights`.
5. `SearchTools` calls SerpAPI and returns `best_flights` and `other_flights`, which the model summarizes in its reply.

## Agent card

| Field | Value |
|---|---|
| Name | Flight Search Agent |
| Skill | `search_flights` – one-way or round-trip search by origin, destination, departure date, optional return date and travel class |
| Protocol version | 0.3.0 |
| Transport | JSON-RPC |
| Streaming / push notifications | Not supported |

Example prompts:

- `Find economy flights from JFK to LAX on 2026-12-15`
- `Find business-class round-trip flights from SFO to LHR departing 2026-12-15 and returning 2026-12-22`

## Tool: `search_flights`

| Parameter | Required | Description |
|---|---|---|
| `origin` | Yes | Origin airport code, e.g. `DFW` |
| `destination` | Yes | Destination airport code, e.g. `ORD` |
| `departureDate` | Yes | `yyyy-MM-dd` |
| `returnDate` | No | `yyyy-MM-dd`; omit for one-way trips |
| `travelClass` | Yes | `economy`, `premium economy`, `business` or `first` |

Prices are requested in USD.

## Tech stack

- Java 21, Spring Boot 4.1
- Spring AI 2.0 (OpenAI chat model, tool calling)
- Spring AI A2A server (`spring-ai-a2a-server-autoconfigure` 0.3.0)
- SerpAPI Google Flights engine

## Requirements

- Java 21
- An OpenAI API key
- A SerpAPI key
- A running [Chroma](https://www.trychroma.com/) instance on `localhost:8000` (the Chroma vector store starter is on the classpath and is auto-configured at startup)

## Configuration

| Environment variable | Purpose |
|---|---|
| `OPENAI_API_KEY` | OpenAI chat and embedding models |
| `GOOGLE_SERP_API_KEY` | SerpAPI Google Flights search |
| `MCP_OAUTH2_ENABLED` | Set to `true` to require OAuth2 Bearer JWT for MCP endpoints |
| `MCP_OAUTH2_REQUIRED_SCOPE` | Required scope for MCP access (default: `mcp.read`) |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` | OAuth2/OIDC issuer used to validate JWT access tokens |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI` | JWK Set endpoint used to validate JWTs when issuer discovery is not available |

Other settings live in `src/main/resources/application.yaml`. Set `app.agent.url` to override the URL advertised in
the agent card (defaults to `http://localhost:<port><context-path>`).

## Run

```bash
export OPENAI_API_KEY=your_openai_key
export GOOGLE_SERP_API_KEY=your_serpapi_key

# optional: start Chroma
docker run -d -p 127.0.0.1:8000:8000 chromadb/chroma

./mvnw spring-boot:run
```

The agent listens on `http://localhost:8084/flight-search-agent/a2a/`.

Check the agent card:

```bash
curl http://localhost:8084/flight-search-agent/a2a/.well-known/agent-card.json
```

## MCP server

The same `search_flights` tool is exposed over MCP using the Streamable HTTP transport:

| Field | Value |
|---|---|
| Endpoint | `http://localhost:8084/flight-search-agent/a2a/mcp` |
| Server name | `flight-search-agent` |
| Tools | `search_flights` |

Point any MCP client that supports Streamable HTTP at the endpoint above (the MCP endpoint shares the app's
servlet context path `/flight-search-agent/a2a/`). To use the legacy SSE transport instead, set
`spring.ai.mcp.server.protocol: sse`, which serves `/sse` and `/mcp/message` under the same context path.

### OAuth2 for MCP

OAuth2 is supported via JWT Bearer tokens (resource-server mode). When enabled, only MCP endpoints are protected
(`/mcp`, `/sse`, and `/mcp/message`); the agent card remains public.

```bash
export MCP_OAUTH2_ENABLED=true
export MCP_OAUTH2_REQUIRED_SCOPE=mcp.read
export SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=https://YOUR_ISSUER/
```

Use either `...JWT_ISSUER_URI` (preferred for OIDC discovery) or `...JWT_JWK_SET_URI`.
When `MCP_OAUTH2_ENABLED=true`, one of these JWT settings is required at startup.

Clients must send an access token that contains the required scope:

```bash
curl -H "Authorization: Bearer <access-token>" \
  http://localhost:8084/flight-search-agent/a2a/mcp
```

## Tests

```bash
./mvnw verify
```

Tests use mocks for OpenAI, Chroma and SerpAPI, so no API keys or running services are needed. `verify` writes a
JaCoCo report to `target/site/jacoco/index.html` and fails the build if line or instruction coverage drops below 90%.

Live LLM response evaluation tests (`FlightSearchLlmEvaluatorTest`, using Spring AI `RelevancyEvaluator` and
`FactCheckingEvaluator`) run against a local Ollama model managed by Testcontainers (`OllamaContainer`), so they do not
consume OpenAI tokens. They require Docker and are skipped automatically when Docker is unavailable:

```bash
./mvnw test -Dtest=FlightSearchLlmEvaluatorTest

# Optional: override the Ollama model (default: llama3.2)
OLLAMA_MODEL=qwen2.5:7b ./mvnw test -Dtest=FlightSearchLlmEvaluatorTest
```

## Project structure

```text
src/main/java/com/learning/flightsearchagent/
├── FlightSearchAgentApplication.java   # entry point
├── configs/
│   ├── AgentCardConfig.java            # A2A agent card and skill
│   ├── AppConfig.java                  # ChatClient, tools, AgentExecutor, embedding model
│   └── McpOAuth2SecurityConfig.java    # Optional OAuth2 protection for MCP endpoints
├── domain/                             # SerpAPI request/response records
└── services/
    └── SearchTools.java                # search_flights tool
```
