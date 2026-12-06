package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FlightOption(
        List<FlightSegment> flights,
        List<Layover> layovers,
        @JsonProperty("total_duration") int totalDuration,
        @JsonProperty("carbon_emissions") CarbonEmissions carbonEmissions,
        int price,
        String type,
        @JsonProperty("airline_logo") String airlineLogo,
        @JsonProperty("booking_token") String bookingToken
) {}
