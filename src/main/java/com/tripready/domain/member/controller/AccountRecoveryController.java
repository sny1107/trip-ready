package com.tripready.domain.member.controller;

import com.tripready.domain.member.dto.FindIdRequest;
import com.tripready.domain.member.dto.FindPasswordRequest;
import com.tripready.domain.member.entity.SecurityQuestion;
import com.tripready.domain.member.service.AccountRecoveryService;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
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

import java.util.List;

/** 아이디(이메일) 찾기 /find-id, 비밀번호 찾기 /find-password (로그인 안 한 사람용) */
@Controller
@RequiredArgsConstructor
public class AccountRecoveryController {

    private final AccountRecoveryService recoveryService;

    @ModelAttribute("securityQuestions")
    public SecurityQuestion[] securityQuestions() {
        return SecurityQuestion.values();
    }

    // ---------- 아이디 찾기 ----------

    @GetMapping("/find-id")
    public String findIdForm(Authentication auth, Model model) {
        if (isLoggedIn(auth)) {
            return "redirect:/";
        }
        model.addAttribute("findIdRequest", new FindIdRequest());
        return "member/find-id";
    }

    @PostMapping("/find-id")
    public String findId(@Valid @ModelAttribute FindIdRequest findIdRequest, BindingResult bindingResult,
                         HttpServletRequest request, Model model) {
        if (bindingResult.hasErrors()) {
            return "member/find-id";
        }
        try {
            List<String> emails = recoveryService.findEmails(
                    findIdRequest.getName(), findIdRequest.getBirthDate(), request.getRemoteAddr());
            model.addAttribute("emails", emails);
        } catch (CustomException e) {
            bindingResult.reject(e.getErrorCode().name(), e.getMessage());
        }
        return "member/find-id";
    }

    // ---------- 비밀번호 찾기 ----------

    @GetMapping("/find-password")
    public String findPasswordForm(Authentication auth, Model model) {
        if (isLoggedIn(auth)) {
            return "redirect:/";
        }
        model.addAttribute("findPasswordRequest", new FindPasswordRequest());
        return "member/find-password";
    }

    @PostMapping("/find-password")
    public String findPassword(@Valid @ModelAttribute FindPasswordRequest findPasswordRequest,
                               BindingResult bindingResult,
                               RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasFieldErrors("newPasswordConfirm")
                && findPasswordRequest.getNewPassword() != null
                && !findPasswordRequest.getNewPassword().equals(findPasswordRequest.getNewPasswordConfirm())) {
            bindingResult.rejectValue("newPasswordConfirm", "mismatch", ErrorCode.PASSWORD_MISMATCH.getMessage());
        }
        if (bindingResult.hasErrors()) {
            return "member/find-password";
        }
        try {
            recoveryService.resetPassword(findPasswordRequest);
        } catch (CustomException e) {
            switch (e.getErrorCode()) {
                case PASSWORD_MISMATCH -> bindingResult.rejectValue("newPasswordConfirm", "mismatch", e.getMessage());
                case SAME_PASSWORD -> bindingResult.rejectValue("newPassword", "same", e.getMessage());
                default -> bindingResult.reject(e.getErrorCode().name(), e.getMessage());
            }
            return "member/find-password";
        }
        redirectAttributes.addFlashAttribute("passwordReset", true);
        return "redirect:/login";
    }

    private boolean isLoggedIn(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
