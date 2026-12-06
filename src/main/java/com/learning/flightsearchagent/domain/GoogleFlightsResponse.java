package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleFlightsResponse(
        @JsonProperty("search_metadata") SearchMetadata searchMetadata,
        @JsonProperty("search_parameters") SearchParameters searchParameters,
        @JsonProperty("best_flights") List<FlightOption> bestFlights,
        @JsonProperty("other_flights") List<FlightOption> otherFlights
) {}

