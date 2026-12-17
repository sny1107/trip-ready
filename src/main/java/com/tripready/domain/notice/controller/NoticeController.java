package com.tripready.domain.notice.controller;

import com.tripready.domain.notice.entity.Notice;
import com.tripready.domain.notice.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 공지사항 (누구나 열람) */
@Controller
@RequiredArgsConstructor
@RequestMapping("/notice")
public class NoticeController {

    private static final int PAGE_SIZE = 10;

    private final NoticeService noticeService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "") String keyword,
                       Model model) {
        Page<Notice> notices = noticeService.getList(keyword, page, PAGE_SIZE);
        model.addAttribute("notices", notices);
        model.addAttribute("keyword", keyword.trim());
        return "notice/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return noticeService.read(id)
                .map(notice -> {
                    model.addAttribute("notice", notice);
                    return "notice/detail";
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("errorMessage", "삭제되었거나 존재하지 않는 공지사항입니다.");
                    return "redirect:/notice";
                });
    }
}
