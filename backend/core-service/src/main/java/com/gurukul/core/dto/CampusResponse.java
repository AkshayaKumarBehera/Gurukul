package com.gurukul.core.dto;

import com.gurukul.core.entity.Campus;

import java.util.UUID;

public record CampusResponse(
        UUID id,
        UUID institutionId,
        String name,
        String city,
        String state,
        String country,
        String timezone) {

    public static CampusResponse from(Campus campus) {
        return new CampusResponse(
                campus.getId(),
                campus.getInstitution().getId(),
                campus.getName(),
                campus.getCity(),
                campus.getState(),
                campus.getCountry(),
                campus.getTimezone());
    }
}
