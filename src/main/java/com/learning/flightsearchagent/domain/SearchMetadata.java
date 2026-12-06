package com.learning.flightsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SearchMetadata(
        String id,
        String status,
        @JsonProperty("json_endpoint") String jsonEndpoint,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("processed_at") String processedAt,
        @JsonProperty("google_flights_url") String googleFlightsUrl,
        @JsonProperty("raw_html_file") String rawHtmlFile,
        @JsonProperty("prettify_html_file") String prettifyHtmlFile,
        @JsonProperty("total_time_taken") double totalTimeTaken
) {}
