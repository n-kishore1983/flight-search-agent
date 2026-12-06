package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Airport(
        String name,
        String id,
        String time
) {}
