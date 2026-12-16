package com.tripready.domain.travel.repository;

import com.tripready.domain.travel.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CountryRepository extends JpaRepository<Country, Long> {

    Optional<Country> findByCountryCodeIgnoreCase(String countryCode);
}