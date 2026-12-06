package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FlightSegment(
        @JsonProperty("departure_airport") Airport departureAirport,
        @JsonProperty("arrival_airport") Airport arrivalAirport,
        int duration,
        String airplane,
        String airline,
        @JsonProperty("airline_logo") String airlineLogo,
        @JsonProperty("travel_class") String travelClass,
        @JsonProperty("flight_number") String flightNumber,
        @JsonProperty("ticket_also_sold_by") List<String> ticketAlsoSoldBy,
        List<String> extensions,
        Boolean overnight,
        @JsonProperty("often_delayed_by_over_30_min") Boolean oftenDelayedByOver30Min
) {}
