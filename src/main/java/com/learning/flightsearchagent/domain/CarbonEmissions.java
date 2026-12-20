package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CarbonEmissions(
        @JsonProperty("this_flight") Integer thisFlight,
        @JsonProperty("typical_for_this_route") Integer typicalForThisRoute,
        @JsonProperty("difference_percent") Integer differencePercent
) {}
