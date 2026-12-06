package com.learning.flightsearchagent.domain;

public record Leg(
        String departureAirport,
        String arrivalAirport,
        String departureTime,
        String arrivalTime,
        int duration,
        String airline,
        String travelClass,
        String flightNumber
) {}

