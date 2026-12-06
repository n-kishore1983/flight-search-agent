package com.learning.flightsearchagent.domain;

import java.util.List;

public record Flight(
        List<Leg> legs,
        int duration,
        double price
) {}

