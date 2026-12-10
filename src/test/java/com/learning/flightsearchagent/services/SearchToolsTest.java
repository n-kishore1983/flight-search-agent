package com.learning.flightsearchagent.services;

import com.learning.flightsearchagent.domain.FlightSearchRequest;
import com.learning.flightsearchagent.domain.GoogleFlightsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParamCount;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

class SearchToolsTest {

    private MockRestServiceServer server;
    private SearchTools searchTools;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        searchTools = new SearchTools(builder.build());
        ReflectionTestUtils.setField(searchTools, "apiKey", "test-api-key");
    }

    @Test
    void oneWaySearchSendsExpectedQueryAndParsesResponse() {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("engine", "google_flights"))
                .andExpect(queryParam("departure_id", "DFW"))
                .andExpect(queryParam("arrival_id", "ORD"))
                .andExpect(queryParam("currency", "USD"))
                .andExpect(queryParam("type", "2"))
                .andExpect(queryParam("outbound_date", "2026-12-20"))
                .andExpect(queryParam("travel_class", "1"))
                .andExpect(queryParam("api_key", "test-api-key"))
                .andExpect(queryParamCount(8))
                .andRespond(withSuccess(new ClassPathResource("google-flights-response.json"), MediaType.APPLICATION_JSON));

        GoogleFlightsResponse response = searchTools.searchFlights(
                new FlightSearchRequest("DFW", "ORD", "2026-12-20", null, "economy"));

        server.verify();
        assertThat(response.bestFlights()).hasSize(1);
        assertThat(response.otherFlights()).hasSize(1);
        assertThat(response.bestFlights().get(0).price()).isEqualTo(129);
    }

    @Test
    void roundTripSearchIncludesReturnDate() {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andExpect(queryParam("type", "1"))
                .andExpect(queryParam("travel_class", "3"))
                .andExpect(queryParam("outbound_date", "2026-12-15"))
                .andExpect(queryParam("return_date", "2026-12-22"))
                .andExpect(queryParamCount(9))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        GoogleFlightsResponse response = searchTools.searchFlights(
                new FlightSearchRequest("SFO", "LHR", "2026-12-15", "2026-12-22", "Business"));

        server.verify();
        assertThat(response.bestFlights()).isNull();
        assertThat(response.otherFlights()).isNull();
    }

    @Test
    void blankReturnDateIsTreatedAsOneWay() {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andExpect(queryParam("type", "2"))
                .andExpect(queryParamCount(8))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        searchTools.searchFlights(new FlightSearchRequest("JFK", "LAX", "2026-12-15", "  ", "economy"));

        server.verify();
    }

    @ParameterizedTest
    @CsvSource({
            "economy, 1",
            "premium economy, 2",
            "BUSINESS, 3",
            "first, 4",
            "unknown, 1"
    })
    void mapsTravelClassToSerpApiCode(String travelClass, String expectedCode) {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andExpect(queryParam("travel_class", expectedCode))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        searchTools.searchFlights(new FlightSearchRequest("JFK", "LAX", "2026-12-15", null, travelClass));

        server.verify();
    }

    @Test
    void emptyResponseBodyReturnsNull() {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andRespond(withSuccess());

        GoogleFlightsResponse response = searchTools.searchFlights(
                new FlightSearchRequest("JFK", "LAX", "2026-12-15", null, "economy"));

        server.verify();
        assertThat(response).isNull();
    }

    @Test
    void serverErrorIsRethrown() {
        server.expect(once(), requestTo(startsWith("https://serpapi.com/search.json")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> searchTools.searchFlights(
                new FlightSearchRequest("JFK", "LAX", "2026-12-15", null, "economy")))
                .isInstanceOf(HttpServerErrorException.class);

        server.verify();
    }
}
