package com.tripready.domain.admin.controller;

import com.tripready.domain.admin.dto.AdminMemberFilter;
import com.tripready.domain.admin.dto.AdminMemberResponse;
import com.tripready.domain.admin.service.AdminMemberService;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.service.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

/**
 * 관리자 페이지: 회원 관리(/admin/members) + 관리자 계정 관리(/admin/accounts)
 * SecurityConfig 에서 /admin/** 는 ADMIN 만 접근 가능
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminMemberController {

    private final AdminMemberService adminMemberService;

    // ===================== 회원 관리 =====================

    @GetMapping("/members")
    public String membersPage(@RequestParam(defaultValue = "all") String type,
                              @AuthenticationPrincipal LoginUser loginUser,
                              Model model) {
        AdminMemberFilter filter = AdminMemberFilter.from(type);

        // 상단 통계 · 탭 숫자용 (전체 목록에서 계산)
        List<AdminMemberResponse> all = adminMemberService.getMembers(AdminMemberFilter.ALL);
        long socialCount = all.stream().filter(AdminMemberResponse::social).count();
        long suspendedCount = all.stream().filter(m -> !m.enabled()).count();

        model.addAttribute("activeMenu", "members");
        model.addAttribute("type", toParam(filter));
        model.addAttribute("members", filter == AdminMemberFilter.ALL ? all : adminMemberService.getMembers(filter));
        model.addAttribute("totalCount", all.size());
        model.addAttribute("localCount", all.size() - socialCount);
        model.addAttribute("socialCount", socialCount);
        model.addAttribute("suspendedCount", suspendedCount);
        model.addAttribute("loginUserId", loginUser.getId());
        return "admin/members";
    }

    @PostMapping("/members/{id}/suspend")
    public String suspend(@PathVariable Long id,
                          @RequestParam(defaultValue = "all") String type,
                          @AuthenticationPrincipal LoginUser loginUser,
                          RedirectAttributes ra) {
        execute(ra, "회원을 제재했습니다. 이 회원은 더 이상 로그인할 수 없습니다.",
                () -> adminMemberService.suspend(loginUser.getId(), id));
        return redirectToMembers(type);
    }

    @PostMapping("/members/{id}/activate")
    public String activate(@PathVariable Long id,
                           @RequestParam(defaultValue = "all") String type,
                           @AuthenticationPrincipal LoginUser loginUser,
                           RedirectAttributes ra) {
        execute(ra, "제재를 해제했습니다.",
                () -> adminMemberService.activate(loginUser.getId(), id));
        return redirectToMembers(type);
    }

    @PostMapping("/members/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(defaultValue = "all") String type,
                         @AuthenticationPrincipal LoginUser loginUser,
                         RedirectAttributes ra) {
        execute(ra, "회원 계정을 삭제했습니다.",
                () -> adminMemberService.delete(loginUser.getId(), id));
        return redirectToMembers(type);
    }

    // ===================== 관리자 계정 관리 =====================

    @GetMapping("/accounts")
    public String accountsPage(@RequestParam(required = false) String q,
                               @AuthenticationPrincipal LoginUser loginUser,
                               Model model) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);

        // 권한을 줄 후보: 일반 회원 중 이메일·닉네임 검색
        List<AdminMemberResponse> users = adminMemberService.getMembersByRole(Role.USER).stream()
                .filter(m -> keyword.isEmpty()
                        || m.email().toLowerCase(Locale.ROOT).contains(keyword)
                        || m.nickname().toLowerCase(Locale.ROOT).contains(keyword))
                .toList();

        model.addAttribute("activeMenu", "accounts");
        model.addAttribute("admins", adminMemberService.getMembersByRole(Role.ADMIN));
        model.addAttribute("users", users);
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("loginUserId", loginUser.getId());
        return "admin/accounts";
    }

    @PostMapping("/accounts/{id}/grant")
    public String grantAdmin(@PathVariable Long id,
                             @AuthenticationPrincipal LoginUser loginUser,
                             RedirectAttributes ra) {
        execute(ra, "관리자 권한을 부여했습니다. 해당 회원이 다시 로그인하면 적용됩니다.",
                () -> adminMemberService.grantAdmin(loginUser.getId(), id));
        return "redirect:/admin/accounts";
    }

    @PostMapping("/accounts/{id}/revoke")
    public String revokeAdmin(@PathVariable Long id,
                              @AuthenticationPrincipal LoginUser loginUser,
                              RedirectAttributes ra) {
        execute(ra, "관리자 권한을 회수했습니다. 해당 회원이 다시 로그인하면 적용됩니다.",
                () -> adminMemberService.revokeAdmin(loginUser.getId(), id));
        return "redirect:/admin/accounts";
    }

    // ===================== 공통 =====================

    /** 작업 실행 → 성공/실패 메시지를 다음 화면에 한 번만 전달 */
    private void execute(RedirectAttributes ra, String successMessage, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("message", successMessage);
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error",
                    "이 회원이 작성한 글 등 연결된 데이터가 있어 삭제할 수 없습니다. 대신 제재 기능을 이용해 주세요.");
        }
    }

    private String redirectToMembers(String type) {
        return "redirect:/admin/members?type=" + toParam(AdminMemberFilter.from(type));
    }

    private String toParam(AdminMemberFilter filter) {
        return filter.name().toLowerCase(Locale.ROOT);
    }
}