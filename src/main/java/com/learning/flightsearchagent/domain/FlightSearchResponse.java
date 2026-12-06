package com.learning.flightsearchagent.domain;

import java.util.List;

public record FlightSearchResponse(
        List<Flight> bestFlights,
        List<Flight> otherFlights
) {}

