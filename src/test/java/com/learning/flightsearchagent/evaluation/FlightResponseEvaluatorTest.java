package com.learning.flightsearchagent.evaluation;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlightResponseEvaluatorTest {

    private static final String USER_QUERY = "Find economy flights from DFW to ORD on 2026-12-20";
    private static String flightSearchContextJson;

    @BeforeAll
    static void loadFixture() throws IOException {
        flightSearchContextJson = new ClassPathResource("google-flights-response.json")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void relevancyEvaluatorPassesForRelevantFlightResponse() {
        ChatModel judgeModel = stubJudgeModel("YES");
        RelevancyEvaluator evaluator = new RelevancyEvaluator(ChatClient.builder(judgeModel));

        String llmResponse = """
                Here are the economy flights from DFW to ORD on 2026-12-20:
                1. American Airlines AA 100 (Nonstop): Departs DFW at 08:00, arrives ORD at 10:30 (150 min) - $129 USD.
                2. United Airlines UA 200 / UA 300 (1 layover in DEN): Departs DFW at 09:00, arrives ORD at 14:30 (330 min) - $189 USD.
                """;

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                llmResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();
        assertThat(result.getScore()).isEqualTo(1.0f);

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        String renderedPrompt = promptCaptor.getValue().getContents();
        assertThat(renderedPrompt)
                .contains(USER_QUERY)
                .contains("AA 100")
                .contains("Dallas/Fort Worth International Airport");
    }

    @Test
    void relevancyEvaluatorFailsForIrrelevantResponse() {
        ChatModel judgeModel = stubJudgeModel("NO");
        RelevancyEvaluator evaluator = new RelevancyEvaluator(ChatClient.builder(judgeModel));

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                "Chicago is known for deep-dish pizza and Millennium Park.");

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
        assertThat(result.getScore()).isEqualTo(0.0f);
    }

    @Test
    void relevancyEvaluatorSupportsCustomFlightPromptTemplate() {
        ChatModel judgeModel = stubJudgeModel("YES");
        PromptTemplate customTemplate = new PromptTemplate("""
                Verify that the flight search response answers the user query using only the provided flight data.
                Respond YES or NO.
                Query: {query}
                Response: {response}
                Context: {context}
                """);

        RelevancyEvaluator evaluator = RelevancyEvaluator.builder()
                .chatClientBuilder(ChatClient.builder(judgeModel))
                .promptTemplate(customTemplate)
                .build();

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                "American Airlines flight AA 100 flies nonstop from DFW to ORD on 2026-12-20 for $129.");

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();
        assertThat(result.getScore()).isEqualTo(1.0f);

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        assertThat(promptCaptor.getValue().getContents())
                .contains("Verify that the flight search response answers the user query");
    }

    @Test
    void factCheckingEvaluatorPassesForGroundedFlightClaims() {
        ChatModel judgeModel = stubJudgeModel("yes");
        FactCheckingEvaluator evaluator = FactCheckingEvaluator.builder(ChatClient.builder(judgeModel)).build();

        String groundedResponse = "American Airlines flight AA 100 departs DFW at 2026-12-20 08:00, "
                + "arrives ORD at 2026-12-20 10:30, and costs $129 in Economy.";

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                groundedResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        assertThat(promptCaptor.getValue().getContents())
                .contains("AA 100")
                .contains("\"price\": 129");
    }

    @Test
    void factCheckingEvaluatorFailsForHallucinatedFlightDetails() {
        ChatModel judgeModel = stubJudgeModel("no");
        FactCheckingEvaluator evaluator = FactCheckingEvaluator.builder(ChatClient.builder(judgeModel)).build();

        String hallucinatedResponse = "Delta flight DL 999 flies nonstop from DFW to ORD on 2026-12-20 for $49.";

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(flightSearchContextJson)),
                hallucinatedResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
    }

    private static ChatModel stubJudgeModel(String verdict) {
        ChatModel chatModel = mock(ChatModel.class);
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(verdict)))));
        return chatModel;
    }
}
