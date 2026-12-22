package com.tripready.domain.member.controller;

import com.tripready.domain.member.dto.SignupRequest;
import com.tripready.domain.member.entity.Gender;
import com.tripready.domain.member.entity.SecurityQuestion;
import com.tripready.domain.member.service.MemberService;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 회원가입·로그인 화면 */
@Controller
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    /** 회원가입 화면의 성별 라디오 버튼, 보안 질문 목록 */
    @ModelAttribute("genders")
    public Gender[] genders() {
        return Gender.values();
    }

    @ModelAttribute("securityQuestions")
    public SecurityQuestion[] securityQuestions() {
        return SecurityQuestion.values();
    }

    @GetMapping("/signup")
    public String signupForm(Authentication auth, Model model) {
        if (isLoggedIn(auth)) {
            return "redirect:/";
        }
        model.addAttribute("signupRequest", new SignupRequest());
        return "member/signup";
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute SignupRequest signupRequest,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasFieldErrors("passwordConfirm")
                && signupRequest.getPassword() != null
                && !signupRequest.getPassword().equals(signupRequest.getPasswordConfirm())) {
            bindingResult.rejectValue("passwordConfirm", "mismatch", ErrorCode.PASSWORD_MISMATCH.getMessage());
        }
        if (bindingResult.hasErrors()) {
            return "member/signup";
        }

        try {
            memberService.signup(signupRequest);
        } catch (CustomException e) {
            switch (e.getErrorCode()) {
                case DUPLICATE_EMAIL -> bindingResult.rejectValue("email", "duplicate", e.getMessage());
                case DUPLICATE_NICKNAME -> bindingResult.rejectValue("nickname", "duplicate", e.getMessage());
                case PASSWORD_MISMATCH -> bindingResult.rejectValue("passwordConfirm", "mismatch", e.getMessage());
                case INVALID_IMAGE -> bindingResult.rejectValue("profileImage", "invalid", e.getMessage());
                default -> bindingResult.reject("signupFailed", e.getMessage());
            }
            return "member/signup";
        }

        redirectAttributes.addFlashAttribute("signupSuccess", true);
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm(Authentication auth) {
        if (isLoggedIn(auth)) {
            return "redirect:/";
        }
        return "member/login";
    }

    private boolean isLoggedIn(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
