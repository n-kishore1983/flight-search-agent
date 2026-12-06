package com.learning.flightsearchagent.configs;

import io.a2a.spec.AgentCapabilities;
import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AgentCardConfig {

    @Bean
    public AgentCard agentCard(@Value("${server.port:8080}") int port,
                               @Value("${server.servlet.context-path:}") String contextPath,
                               @Value("${app.agent.url:}") String configuredUrl) {
        String url = configuredUrl.isBlank() ? "http://localhost:" + port + contextPath : configuredUrl;

        AgentSkill flightSearchSkill = new AgentSkill.Builder()
                .id("search_flights")
                .name("Search Flights")
                .description("Searches for one-way or round-trip flights by origin, destination, departure date, optional return date, and travel class.")
                .tags(List.of("flights", "flight-search", "travel"))
                .examples(List.of(
                        "Find economy flights from JFK to LAX on 2026-12-15",
                        "Find business-class round-trip flights from SFO to LHR departing 2026-12-15 and returning 2026-12-22"))
                .inputModes(List.of("text"))
                .outputModes(List.of("text"))
                .build();

        return new AgentCard.Builder()
                .name("Flight Search Agent")
                .description("Finds flight options using Google Flights search results, including prices, schedules, and available itineraries.")
                .url(url)
                .version("0.0.1")
                .protocolVersion("0.3.0")
                .preferredTransport("JSONRPC")
                .capabilities(new AgentCapabilities.Builder()
                        .streaming(false)
                        .pushNotifications(false)
                        .stateTransitionHistory(false)
                        .build())
                .defaultInputModes(List.of("text"))
                .defaultOutputModes(List.of("application/json"))
                .skills(List.of(flightSearchSkill))
                .build();
    }
}
