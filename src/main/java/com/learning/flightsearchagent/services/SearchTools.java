package com.learning.flightsearchagent.services;

import com.learning.flightsearchagent.domain.*;
import com.learning.flightsearchagent.domain.FlightSearchRequest;
import com.learning.flightsearchagent.domain.GoogleFlightsResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class SearchTools {

    private static final Logger log = LoggerFactory.getLogger(SearchTools.class);

    @Value("${serpapi.api-key:}")
    private String apiKey;

    private final RestClient restClient;

    public SearchTools() {
        this(RestClient.create());
    }

    SearchTools(RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Search for flights using SerpAPI Google Flights engine.
     *
     * @param flightSearchRequest contains origin, destination, departureDate, returnDate, travelClass
     * @return Raw JSON response as a String
     */
    @Tool(description = "Get flight search results from SerpAPI Google Flights engine", name = "search_flights")
    @McpTool(description = "Get flight search results from SerpAPI Google Flights engine", name = "search_flights")
    public GoogleFlightsResponse searchFlights(FlightSearchRequest flightSearchRequest) {
        log.info("Starting flight search for {} -> {} on {} (tripType={}, travelClass={})",
                flightSearchRequest.origin(),
                flightSearchRequest.destination(),
                flightSearchRequest.departureDate(),
                flightSearchRequest.returnDate() != null && !flightSearchRequest.returnDate().isBlank() ? "round-trip" : "one-way",
                flightSearchRequest.travelClass());

        try {
            final String returnDate = flightSearchRequest.returnDate();
            final boolean isRoundTrip = returnDate != null && !returnDate.isBlank();
            final int tripType = isRoundTrip ? 1 : 2; // 1 = round-trip, 2 = one-way

            final int travelClassCode = switch (flightSearchRequest.travelClass().toLowerCase()) {
                case "premium economy" -> 2;
                case "business" -> 3;
                case "first" -> 4;
                default -> 1; // economy
            };

            GoogleFlightsResponse flightSearchResponse = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .scheme("https")
                                .host("serpapi.com")
                                .path("/search.json")
                                .queryParam("engine", "google_flights")
                                .queryParam("departure_id", flightSearchRequest.origin())
                                .queryParam("arrival_id", flightSearchRequest.destination())
                                .queryParam("currency", "USD")
                                .queryParam("type", tripType)
                                .queryParam("outbound_date", flightSearchRequest.departureDate())
                                .queryParam("travel_class", travelClassCode)
                                .queryParam("api_key", apiKey);

                        if (isRoundTrip) {
                            builder = builder.queryParam("return_date", returnDate);
                        }

                        return builder.build();
                    })
                    .retrieve()
                    .body(GoogleFlightsResponse.class);

            int bestFlights = flightSearchResponse != null && flightSearchResponse.bestFlights() != null ? flightSearchResponse.bestFlights().size() : 0;
            int otherFlights = flightSearchResponse != null && flightSearchResponse.otherFlights() != null ? flightSearchResponse.otherFlights().size() : 0;

            log.info("Flight search completed for {} -> {} on {}. bestFlights={}, otherFlights={}",
                    flightSearchRequest.origin(),
                    flightSearchRequest.destination(),
                    flightSearchRequest.departureDate(),
                    bestFlights,
                    otherFlights);

            return flightSearchResponse;
        } catch (Exception e) {
            log.error("Flight search failed for {} -> {} on {}", flightSearchRequest.origin(), flightSearchRequest.destination(), flightSearchRequest.departureDate(), e);
            throw e;
        }
    }

}
