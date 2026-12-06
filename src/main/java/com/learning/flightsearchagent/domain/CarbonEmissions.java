package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CarbonEmissions(
        @JsonProperty("this_flight") int thisFlight,
        @JsonProperty("typical_for_this_route") int typicalForThisRoute,
        @JsonProperty("difference_percent") int differencePercent
) {}
