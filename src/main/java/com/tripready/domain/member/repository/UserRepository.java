package com.tripready.domain.member.repository;

import com.tripready.domain.member.entity.AuthProvider;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);

    boolean existsByRole(Role role);

    List<User> findAllByNameAndBirthDate(String name, LocalDate birthDate);

    Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);
}
