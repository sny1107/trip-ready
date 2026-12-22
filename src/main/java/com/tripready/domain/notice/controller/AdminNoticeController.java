package com.tripready.domain.notice.controller;

import com.tripready.domain.notice.dto.NoticeForm;
import com.tripready.domain.notice.entity.NoticeCategory;
import com.tripready.domain.notice.service.NoticeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 관리자 공지사항 관리 (/admin/** 는 SecurityConfig 에서 ADMIN 만 허용) */
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/notices")
public class AdminNoticeController {

    private static final int PAGE_SIZE = 15;
    private static final String MENU = "notices";

    private final NoticeService noticeService;

    @ModelAttribute("categories")
    public NoticeCategory[] categories() {
        return NoticeCategory.values();
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return MENU;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "") String keyword,
                       Model model) {
        model.addAttribute("notices", noticeService.getList(keyword, page, PAGE_SIZE));
        model.addAttribute("keyword", keyword.trim());
        return "admin/notices";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("noticeForm", new NoticeForm());
        model.addAttribute("noticeId", null);
        return "admin/notice-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute NoticeForm noticeForm, BindingResult binding,
                         Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("noticeId", null);
            return "admin/notice-form";
        }
        noticeService.create(noticeForm);
        ra.addFlashAttribute("successMessage", "공지사항을 등록했습니다.");
        return "redirect:/admin/notices";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return noticeService.find(id)
                .map(notice -> {
                    model.addAttribute("noticeForm", NoticeForm.from(notice));
                    model.addAttribute("noticeId", id);
                    return "admin/notice-form";
                })
                .orElseGet(() -> notFound(ra));
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute NoticeForm noticeForm,
                         BindingResult binding, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("noticeId", id);
            return "admin/notice-form";
        }
        if (!noticeService.update(id, noticeForm)) {
            return notFound(ra);
        }
        ra.addFlashAttribute("successMessage", "공지사항을 수정했습니다.");
        return "redirect:/admin/notices";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        noticeService.delete(id);
        ra.addFlashAttribute("successMessage", "공지사항을 삭제했습니다.");
        return "redirect:/admin/notices";
    }

    private String notFound(RedirectAttributes ra) {
        ra.addFlashAttribute("errorMessage", "삭제되었거나 존재하지 않는 공지사항입니다.");
        return "redirect:/admin/notices";
    }
}
