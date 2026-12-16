package com.tripready.domain.travel.dto;

import com.tripready.domain.travel.entity.City;

public record CityResponse(
        Long cityId,
        String countryCode,
        String cityName,
        String mainAirportCode,
        String mainAirportName,
        String consulateContact
) {
    public static CityResponse from(City city) {
        return new CityResponse(
                city.getId(),
                city.getCountry().getCountryCode(),
                city.getCityName(),
                city.getMainAirportCode(),
                city.getMainAirportName(),
                city.getConsulateContact()
        );
    }
}