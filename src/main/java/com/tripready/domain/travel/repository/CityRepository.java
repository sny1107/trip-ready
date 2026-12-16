package com.tripready.domain.travel.repository;

import com.tripready.domain.travel.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, Long> {

    List<City> findByCountry_CountryCodeIgnoreCaseOrderByIdAsc(String countryCode);

    Optional<City> findByMainAirportCodeIgnoreCase(String mainAirportCode);
}