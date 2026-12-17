package com.tripready.domain.admin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 관리자 페이지 뷰 컨트롤러 (/admin)
 * - /admin 및 /admin/travel/add : 서비스 국가 및 지역 추가 대시보드
 * - /admin/travel/manage        : 서비스 및 지역의 정보 조회 및 수정 대시보드
 * - /admin/members, /notices, /accounts : 다른 팀원 구현용 빈 화면
 */
@Controller
@RequestMapping("/admin")
public class AdminPageController {

    @GetMapping({"", "/", "/travel/add"})
    public String travelAddPage(Model model) {
        model.addAttribute("activeMenu", "travel-add");
        return "admin/travel-add";
    }

    @GetMapping("/travel/manage")
    public String travelManagePage(Model model) {
        model.addAttribute("activeMenu", "travel-manage");
        return "admin/travel-manage";
    }

    @GetMapping("/members")
    public String membersPlaceholderPage(Model model) {
        model.addAttribute("activeMenu", "members");
        return "admin/members";
    }

    @GetMapping("/notices")
    public String noticesPlaceholderPage(Model model) {
        model.addAttribute("activeMenu", "notices");
        return "admin/notices";
    }

    @GetMapping("/accounts")
    public String accountsPlaceholderPage(Model model) {
        model.addAttribute("activeMenu", "accounts");
        return "admin/accounts";
    }
}
