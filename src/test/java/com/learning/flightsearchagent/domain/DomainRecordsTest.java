package com.learning.flightsearchagent.domain;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DomainRecordsTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void deserializesGoogleFlightsResponse() throws Exception {
        GoogleFlightsResponse response;
        try (var in = getClass().getResourceAsStream("/google-flights-response.json")) {
            response = mapper.readValue(in, GoogleFlightsResponse.class);
        }

        SearchMetadata metadata = response.searchMetadata();
        assertThat(metadata.id()).isEqualTo("search-123");
        assertThat(metadata.status()).isEqualTo("Success");
        assertThat(metadata.jsonEndpoint()).isEqualTo("https://serpapi.com/searches/search-123.json");
        assertThat(metadata.createdAt()).isEqualTo("2026-12-01 10:00:00 UTC");
        assertThat(metadata.processedAt()).isEqualTo("2026-12-01 10:00:01 UTC");
        assertThat(metadata.googleFlightsUrl()).isEqualTo("https://www.google.com/travel/flights");
        assertThat(metadata.rawHtmlFile()).isEqualTo("https://serpapi.com/searches/search-123.html");
        assertThat(metadata.prettifyHtmlFile()).isEqualTo("https://serpapi.com/searches/search-123.prettify");
        assertThat(metadata.totalTimeTaken()).isEqualTo(1.5);

        SearchParameters parameters = response.searchParameters();
        assertThat(parameters.engine()).isEqualTo("google_flights");
        assertThat(parameters.hl()).isEqualTo("en");
        assertThat(parameters.gl()).isEqualTo("us");
        assertThat(parameters.type()).isEqualTo("2");
        assertThat(parameters.departureId()).isEqualTo("DFW");
        assertThat(parameters.arrivalId()).isEqualTo("ORD");
        assertThat(parameters.outboundDate()).isEqualTo("2026-12-20");
        assertThat(parameters.travelClass()).isEqualTo(1);
        assertThat(parameters.currency()).isEqualTo("USD");

        assertThat(response.bestFlights()).hasSize(1);
        assertThat(response.otherFlights()).hasSize(1);

        FlightOption best = response.bestFlights().get(0);
        assertThat(best.totalDuration()).isEqualTo(150);
        assertThat(best.price()).isEqualTo(129);
        assertThat(best.type()).isEqualTo("One way");
        assertThat(best.airlineLogo()).isEqualTo("https://example.com/aa.png");
        assertThat(best.bookingToken()).isEqualTo("token-abc");
        assertThat(best.layovers()).isNull();

        CarbonEmissions emissions = best.carbonEmissions();
        assertThat(emissions.thisFlight()).isEqualTo(100000);
        assertThat(emissions.typicalForThisRoute()).isEqualTo(110000);
        assertThat(emissions.differencePercent()).isEqualTo(-9);

        FlightSegment segment = best.flights().get(0);
        assertThat(segment.departureAirport()).isEqualTo(new Airport("Dallas/Fort Worth International Airport", "DFW", "2026-12-20 08:00"));
        assertThat(segment.arrivalAirport().id()).isEqualTo("ORD");
        assertThat(segment.arrivalAirport().name()).isEqualTo("O'Hare International Airport");
        assertThat(segment.arrivalAirport().time()).isEqualTo("2026-12-20 10:30");
        assertThat(segment.duration()).isEqualTo(150);
        assertThat(segment.airplane()).isEqualTo("Boeing 737");
        assertThat(segment.airline()).isEqualTo("American");
        assertThat(segment.airlineLogo()).isEqualTo("https://example.com/aa.png");
        assertThat(segment.travelClass()).isEqualTo("Economy");
        assertThat(segment.flightNumber()).isEqualTo("AA 100");
        assertThat(segment.ticketAlsoSoldBy()).containsExactly("Alaska");
        assertThat(segment.extensions()).containsExactly("Wi-Fi for a fee");
        assertThat(segment.overnight()).isNull();
        assertThat(segment.oftenDelayedByOver30Min()).isTrue();

        Layover layover = response.otherFlights().get(0).layovers().get(0);
        assertThat(layover.duration()).isEqualTo(60);
        assertThat(layover.name()).isEqualTo("Denver International Airport");
        assertThat(layover.id()).isEqualTo("DEN");
    }

    @Test
    void ignoresUnknownProperties() throws Exception {
        Airport airport = mapper.readValue("{\"name\":\"JFK\",\"id\":\"JFK\",\"time\":\"t\",\"unknown\":1}", Airport.class);

        assertThat(airport.id()).isEqualTo("JFK");
    }

    @Test
    void buildsSimplifiedFlightRecords() {
        Leg leg = new Leg("DFW", "ORD", "08:00", "10:30", 150, "American", "Economy", "AA 100");
        Flight flight = new Flight(List.of(leg), 150, 129.0);
        FlightSearchResponse response = new FlightSearchResponse(List.of(flight), List.of());

        assertThat(response.bestFlights()).containsExactly(flight);
        assertThat(response.otherFlights()).isEmpty();
        assertThat(flight.legs()).containsExactly(leg);
        assertThat(flight.duration()).isEqualTo(150);
        assertThat(flight.price()).isEqualTo(129.0);
        assertThat(leg.departureAirport()).isEqualTo("DFW");
        assertThat(leg.arrivalAirport()).isEqualTo("ORD");
        assertThat(leg.departureTime()).isEqualTo("08:00");
        assertThat(leg.arrivalTime()).isEqualTo("10:30");
        assertThat(leg.duration()).isEqualTo(150);
        assertThat(leg.airline()).isEqualTo("American");
        assertThat(leg.travelClass()).isEqualTo("Economy");
        assertThat(leg.flightNumber()).isEqualTo("AA 100");
    }

    @Test
    void flightSearchRequestExposesFields() {
        FlightSearchRequest request = new FlightSearchRequest("DFW", "ORD", "2026-12-20", null, "economy");

        assertThat(request.origin()).isEqualTo("DFW");
        assertThat(request.destination()).isEqualTo("ORD");
        assertThat(request.departureDate()).isEqualTo("2026-12-20");
        assertThat(request.returnDate()).isNull();
        assertThat(request.travelClass()).isEqualTo("economy");
    }
}
