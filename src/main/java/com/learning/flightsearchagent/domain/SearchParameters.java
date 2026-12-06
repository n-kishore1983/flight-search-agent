package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SearchParameters(
        String engine,
        String hl,
        String gl,
        String type,
        @JsonProperty("departure_id") String departureId,
        @JsonProperty("arrival_id") String arrivalId,
        @JsonProperty("outbound_date") String outboundDate,
        @JsonProperty("travel_class") int travelClass,
        String currency
) {}
