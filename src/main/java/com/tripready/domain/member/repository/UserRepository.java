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

    // ===== 관리자 페이지 =====

    /** 남은 관리자 수 확인용 (마지막 관리자 권한 회수 방지) */
    long countByRole(Role role);                  // ← 추가

    /** 최근 가입 순 회원 목록 */
    List<User> findAllByOrderByIdDesc();          // ← 추가
}