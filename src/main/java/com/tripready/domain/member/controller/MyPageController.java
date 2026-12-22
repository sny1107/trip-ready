package com.tripready.domain.member.controller;

import com.tripready.domain.member.dto.MyProfileResponse;
import com.tripready.domain.member.dto.PasswordChangeRequest;
import com.tripready.domain.member.dto.ProfileUpdateRequest;
import com.tripready.domain.member.dto.RecoveryInfoUpdateRequest;
import com.tripready.domain.member.entity.Gender;
import com.tripready.domain.member.entity.SecurityQuestion;
import com.tripready.domain.member.dto.WithdrawRequest;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.service.LoginUser;
import com.tripready.domain.member.service.MemberService;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 마이페이지: 내 정보 보기, 프로필(닉네임·사진) 수정, 비밀번호 변경, 회원 탈퇴
 * 주소는 모두 /mypage/** 라서 로그인한 사람만 들어올 수 있습니다 (SecurityConfig).
 */
@Controller
@RequestMapping("/mypage")
@RequiredArgsConstructor
public class MyPageController {

    private final MemberService memberService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    @ModelAttribute("genders")
    public Gender[] genders() {
        return Gender.values();
    }

    @ModelAttribute("securityQuestions")
    public SecurityQuestion[] securityQuestions() {
        return SecurityQuestion.values();
    }

    @GetMapping
    public String mypage() {
        return "redirect:/mypage/profile";
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal LoginUser loginUser, Model model) {
        fillPage(model, memberService.getUser(loginUser.getId()));
        return "member/mypage";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateRequest profileForm,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal LoginUser loginUser,
                                HttpServletRequest request, HttpServletResponse response,
                                RedirectAttributes redirectAttributes, Model model) {
        if (bindingResult.hasErrors()) {
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        User updated;
        try {
            updated = memberService.updateProfile(loginUser.getId(), profileForm);
        } catch (CustomException e) {
            switch (e.getErrorCode()) {
                case DUPLICATE_NICKNAME -> bindingResult.rejectValue("nickname", "duplicate", e.getMessage());
                case INVALID_IMAGE -> bindingResult.rejectValue("profileImage", "invalid", e.getMessage());
                default -> bindingResult.reject("profileFailed", e.getMessage());
            }
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        refreshLogin(updated, request, response);
        redirectAttributes.addFlashAttribute("profileUpdated", true);
        return "redirect:/mypage/profile";
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeRequest passwordForm,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal LoginUser loginUser,
                                 HttpServletRequest request, HttpServletResponse response,
                                 RedirectAttributes redirectAttributes, Model model) {
        if (!bindingResult.hasFieldErrors("newPasswordConfirm")
                && passwordForm.getNewPassword() != null
                && !passwordForm.getNewPassword().equals(passwordForm.getNewPasswordConfirm())) {
            bindingResult.rejectValue("newPasswordConfirm", "mismatch", ErrorCode.PASSWORD_MISMATCH.getMessage());
        }
        if (bindingResult.hasErrors()) {
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        User updated;
        try {
            updated = memberService.changePassword(loginUser.getId(), passwordForm);
        } catch (CustomException e) {
            switch (e.getErrorCode()) {
                case WRONG_CURRENT_PASSWORD -> bindingResult.rejectValue("currentPassword", "wrong", e.getMessage());
                case PASSWORD_MISMATCH -> bindingResult.rejectValue("newPasswordConfirm", "mismatch", e.getMessage());
                case SAME_PASSWORD -> bindingResult.rejectValue("newPassword", "same", e.getMessage());
                default -> bindingResult.reject("passwordFailed", e.getMessage());
            }
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        refreshLogin(updated, request, response);
        redirectAttributes.addFlashAttribute("passwordChanged", true);
        return "redirect:/mypage/profile";
    }

    /** 아이디·비밀번호 찾기 정보 등록/수정 (이메일 가입 회원만) */
    @PostMapping("/recovery-info")
    public String updateRecoveryInfo(@Valid @ModelAttribute("recoveryForm") RecoveryInfoUpdateRequest recoveryForm,
                                     BindingResult bindingResult,
                                     @AuthenticationPrincipal LoginUser loginUser,
                                     RedirectAttributes redirectAttributes, Model model) {
        if (bindingResult.hasErrors()) {
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        try {
            memberService.updateRecoveryInfo(loginUser.getId(), recoveryForm);
        } catch (CustomException e) {
            if (e.getErrorCode() == ErrorCode.WRONG_CURRENT_PASSWORD) {
                bindingResult.rejectValue("currentPassword", "wrong", e.getMessage());
            } else {
                bindingResult.reject("recoveryFailed", e.getMessage());
            }
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        redirectAttributes.addFlashAttribute("recoveryUpdated", true);
        return "redirect:/mypage/profile";
    }

    @PostMapping("/withdraw")
    public String withdraw(@Valid @ModelAttribute("withdrawForm") WithdrawRequest withdrawForm,
                           BindingResult bindingResult,
                           @AuthenticationPrincipal LoginUser loginUser,
                           HttpServletRequest request, HttpServletResponse response,
                           RedirectAttributes redirectAttributes, Model model) {
        if (bindingResult.hasErrors()) {
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        try {
            memberService.withdraw(loginUser.getId(), withdrawForm);
        } catch (CustomException e) {
            if (e.getErrorCode() == ErrorCode.WRONG_CURRENT_PASSWORD) {
                bindingResult.rejectValue("password", "wrong", "비밀번호가 올바르지 않습니다.");
            } else {
                bindingResult.reject("withdrawFailed", e.getMessage());
            }
            fillPage(model, memberService.getUser(loginUser.getId()));
            return "member/mypage";
        }
        // 탈퇴했으니 로그아웃 처리 (세션 삭제)
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        redirectAttributes.addFlashAttribute("withdrawn", true);   // 메인 화면에서 "탈퇴 완료" 안내용
        return "redirect:/";
    }

    /** 화면에 필요한 값 채우기. 에러로 다시 보여줄 때는 사용자가 입력한 폼 값을 그대로 둡니다. */
    private void fillPage(Model model, User user) {
        model.addAttribute("profile", MyProfileResponse.from(user));
        if (!model.containsAttribute("profileForm")) {
            ProfileUpdateRequest form = new ProfileUpdateRequest();
            form.setNickname(user.getNickname());
            model.addAttribute("profileForm", form);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeRequest());
        }
        if (!model.containsAttribute("recoveryForm")) {
            RecoveryInfoUpdateRequest form = new RecoveryInfoUpdateRequest();
            form.setName(user.getName());
            form.setBirthDate(user.getBirthDate());
            form.setGender(user.getGender());
            form.setSecurityQuestion(user.getSecurityQuestion());
            model.addAttribute("recoveryForm", form);
        }
        if (!model.containsAttribute("withdrawForm")) {
            model.addAttribute("withdrawForm", new WithdrawRequest());
        }
    }

    /** 닉네임·사진·비밀번호가 바뀌면 세션의 로그인 정보도 새로 바꿔서, 헤더에 바로 반영되게 합니다. */
    private void refreshLogin(User user, HttpServletRequest request, HttpServletResponse response) {
        LoginUser principal = new LoginUser(user);
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        UsernamePasswordAuthenticationToken auth =
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        if (current != null) {
            auth.setDetails(current.getDetails());
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
