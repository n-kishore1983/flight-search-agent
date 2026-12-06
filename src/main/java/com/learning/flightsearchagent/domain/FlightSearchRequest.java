package com.learning.flightsearchagent.domain;


import org.springframework.ai.tool.annotation.ToolParam;

public record FlightSearchRequest(@ToolParam(description = "origin airport") String origin,
                                  @ToolParam(description = "destination airport") String destination,
                                  @ToolParam(description = "departure date in yyyy-MM-dd format") String departureDate,
                                  @ToolParam(description = "return date in yyyy-MM-dd format. not needed for one way trips", required = false) String returnDate,
                                  @ToolParam(description = "travel class, e.g., economy, business, first") String travelClass){

}
