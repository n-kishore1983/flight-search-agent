package com.learning.flightsearchagent.configs;

import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgentCardConfigTest {

    private final AgentCardConfig config = new AgentCardConfig();

    @Test
    void buildsUrlFromPortAndContextPathWhenNoUrlConfigured() {
        AgentCard card = config.agentCard(8084, "/flight-search-agent/a2a/", "");

        assertThat(card.url()).isEqualTo("http://localhost:8084/flight-search-agent/a2a/");
    }

    @Test
    void usesConfiguredUrlWhenPresent() {
        AgentCard card = config.agentCard(8084, "/flight-search-agent/a2a/", "https://agents.example.com/flights/");

        assertThat(card.url()).isEqualTo("https://agents.example.com/flights/");
    }

    @Test
    void describesFlightSearchSkill() {
        AgentCard card = config.agentCard(8080, "", "");

        assertThat(card.name()).isEqualTo("Flight Search Agent");
        assertThat(card.version()).isEqualTo("0.0.1");
        assertThat(card.protocolVersion()).isEqualTo("0.3.0");
        assertThat(card.preferredTransport()).isEqualTo("JSONRPC");
        assertThat(card.capabilities().streaming()).isFalse();
        assertThat(card.capabilities().pushNotifications()).isFalse();
        assertThat(card.capabilities().stateTransitionHistory()).isFalse();
        assertThat(card.defaultInputModes()).containsExactly("text");
        assertThat(card.defaultOutputModes()).containsExactly("application/json");

        assertThat(card.skills()).hasSize(1);
        AgentSkill skill = card.skills().get(0);
        assertThat(skill.id()).isEqualTo("search_flights");
        assertThat(skill.name()).isEqualTo("Search Flights");
        assertThat(skill.tags()).containsExactly("flights", "flight-search", "travel");
        assertThat(skill.examples()).hasSize(2);
    }
}
