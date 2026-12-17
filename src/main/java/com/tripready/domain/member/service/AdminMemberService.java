package com.tripready.domain.admin.service;

import com.tripready.domain.admin.dto.AdminMemberFilter;
import com.tripready.domain.admin.dto.AdminMemberResponse;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 관리자 페이지: 회원 관리(목록·제재·삭제) + 관리자 계정 관리(권한 부여·회수)
 *
 * 안전 규칙
 * 1. 본인 계정에는 제재·삭제·권한 변경 불가
 * 2. 관리자 계정은 제재·삭제 불가 → 먼저 권한 회수
 * 3. 마지막 남은 관리자의 권한은 회수 불가
 * 4. 제재 중인 회원에게는 관리자 권한 부여 불가
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminMemberService {

    private final UserRepository userRepository;

    // ---------------- 조회 ----------------

    public List<AdminMemberResponse> getMembers(AdminMemberFilter filter) {
        return userRepository.findAllByOrderByIdDesc().stream()
                .filter(filter::matches)
                .map(AdminMemberResponse::from)
                .toList();
    }

    public List<AdminMemberResponse> getMembersByRole(Role role) {
        return userRepository.findAllByOrderByIdDesc().stream()
                .filter(user -> user.getRole() == role)
                .map(AdminMemberResponse::from)
                .toList();
    }

    // ---------------- 회원 관리 ----------------

    @Transactional
    public void suspend(Long loginUserId, Long targetId) {
        User target = findTarget(loginUserId, targetId);
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalStateException("관리자 계정은 제재할 수 없습니다. 먼저 관리자 권한을 회수해 주세요.");
        }
        target.suspend();   // 더티 체킹: save() 없이도 트랜잭션이 끝날 때 UPDATE 실행
    }

    @Transactional
    public void activate(Long loginUserId, Long targetId) {
        User target = findTarget(loginUserId, targetId);
        target.activate();
    }

    @Transactional
    public void delete(Long loginUserId, Long targetId) {
        User target = findTarget(loginUserId, targetId);
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalStateException("관리자 계정은 삭제할 수 없습니다. 먼저 관리자 권한을 회수해 주세요.");
        }
        userRepository.delete(target);
        userRepository.flush();   // 다른 테이블이 이 회원을 참조하면 여기서 바로 에러가 나도록
    }

    // ---------------- 관리자 계정 관리 ----------------

    @Transactional
    public void grantAdmin(Long loginUserId, Long targetId) {
        User target = findTarget(loginUserId, targetId);
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalStateException("이미 관리자 권한이 있는 회원입니다.");
        }
        if (!target.isEnabled()) {
            throw new IllegalStateException("제재 중인 회원에게는 관리자 권한을 줄 수 없습니다.");
        }
        target.changeRole(Role.ADMIN);
    }

    @Transactional
    public void revokeAdmin(Long loginUserId, Long targetId) {
        User target = findTarget(loginUserId, targetId);
        if (target.getRole() != Role.ADMIN) {
            throw new IllegalStateException("관리자 권한이 없는 회원입니다.");
        }
        if (userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new IllegalStateException("마지막 남은 관리자의 권한은 회수할 수 없습니다.");
        }
        target.changeRole(Role.USER);
    }

    // ---------------- 공통 ----------------

    /** 대상 회원 조회 + 본인 계정 보호 */
    private User findTarget(Long loginUserId, Long targetId) {
        if (Objects.equals(loginUserId, targetId)) {
            throw new IllegalStateException("본인 계정에는 이 작업을 할 수 없습니다.");
        }
        return userRepository.findById(targetId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회원입니다."));
    }
}