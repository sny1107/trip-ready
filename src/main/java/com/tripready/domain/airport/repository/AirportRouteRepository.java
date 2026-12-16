package com.tripready.domain.airport.repository;

import com.tripready.domain.airport.entity.AirportRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AirportRouteRepository extends JpaRepository<AirportRoute, Long> {

    List<AirportRoute> findByCity_IdAndOperatingTrue(Long cityId);

    Optional<AirportRoute> findByDepAirportCodeIgnoreCaseAndArrAirportCodeIgnoreCase(
            String depAirportCode, String arrAirportCode
    );

    Optional<AirportRoute> findByCity_IdAndDepAirportCodeIgnoreCaseAndArrAirportCodeIgnoreCase(
            Long cityId, String depAirportCode, String arrAirportCode
    );
}