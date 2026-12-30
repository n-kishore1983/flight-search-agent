package com.learning.flightsearchagent.evaluation;

import com.learning.flightsearchagent.domain.FlightSearchRequest;
import com.learning.flightsearchagent.domain.GoogleFlightsResponse;
import com.learning.flightsearchagent.services.SearchTools;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Live LLM evaluation tests using Spring AI evaluators against the configured OpenAI model.
 * Enabled automatically when {@code OPENAI_API_KEY} is set in the environment.
 */
@SpringBootTest(properties = "app.security.oauth2.enabled=false")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class FlightSearchLlmEvaluatorTest {

    private static final String USER_QUERY = "Find economy flights from DFW to ORD on 2026-12-20";
    private static String flightSearchContextJson;
    private static GoogleFlightsResponse fixtureResponse;

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private SearchTools searchTools;

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private ChatModel chatModel;

    @BeforeAll
    static void loadFixture() throws IOException {
        flightSearchContextJson = new ClassPathResource("google-flights-response.json")
                .getContentAsString(StandardCharsets.UTF_8);
        fixtureResponse = JsonMapper.builder().build()
                .readValue(flightSearchContextJson, GoogleFlightsResponse.class);
    }

    @Test
    void flightSearchResponseIsRelevantAndFactuallyGrounded() {
        when(searchTools.searchFlights(any(FlightSearchRequest.class))).thenReturn(fixtureResponse);

        String response = chatClient.prompt()
                .user(USER_QUERY)
                .call()
                .content();

        assertThat(response).isNotBlank();

        ArgumentCaptor<FlightSearchRequest> requestCaptor = ArgumentCaptor.forClass(FlightSearchRequest.class);
        verify(searchTools, atLeastOnce()).searchFlights(requestCaptor.capture());
        FlightSearchRequest toolRequest = requestCaptor.getValue();
        assertThat(toolRequest.origin()).isEqualToIgnoringCase("DFW");
        assertThat(toolRequest.destination()).isEqualToIgnoringCase("ORD");
        assertThat(toolRequest.departureDate()).isEqualTo("2026-12-20");

        EvaluationRequest evaluationRequest = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                response);

        RelevancyEvaluator relevancyEvaluator = new RelevancyEvaluator(ChatClient.builder(chatModel));
        EvaluationResponse relevancyResult = relevancyEvaluator.evaluate(evaluationRequest);
        assertThat(relevancyResult.isPass())
                .as("Expected LLM response to be relevant to query '%s', response was: %s", USER_QUERY, response)
                .isTrue();
        assertThat(relevancyResult.getScore()).isEqualTo(1.0f);

        FactCheckingEvaluator factCheckingEvaluator = FactCheckingEvaluator.builder(ChatClient.builder(chatModel)).build();
        EvaluationResponse factCheckResult = factCheckingEvaluator.evaluate(evaluationRequest);
        assertThat(factCheckResult.isPass())
                .as("Expected LLM response to be factually grounded in flight search results, response was: %s", response)
                .isTrue();
    }

    @Test
    void relevancyEvaluatorRejectsOffTopicResponse() {
        RelevancyEvaluator relevancyEvaluator = new RelevancyEvaluator(ChatClient.builder(chatModel));

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                "The Eiffel Tower in Paris was completed in 1889 for the World's Fair.");

        EvaluationResponse result = relevancyEvaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
        assertThat(result.getScore()).isEqualTo(0.0f);
    }

    @Test
    void factCheckingEvaluatorRejectsHallucinatedFlightDetails() {
        FactCheckingEvaluator factCheckingEvaluator = FactCheckingEvaluator.builder(ChatClient.builder(chatModel)).build();

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                "Delta Airlines flight DL 999 flies nonstop from DFW to ORD on 2026-12-20 for $49 in First Class.");

        EvaluationResponse result = factCheckingEvaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
    }
}
