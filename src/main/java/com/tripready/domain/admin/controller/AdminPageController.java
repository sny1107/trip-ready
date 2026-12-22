package com.tripready.domain.admin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 관리자 페이지 뷰 컨트롤러 (/admin)
 * - /admin 및 /admin/travel/add : 서비스 국가 및 지역 추가 대시보드
 * - /admin/travel/manage        : 서비스 및 지역의 정보 조회 및 수정 대시보드
 * - /admin/members, /admin/accounts : 회원 관리 · 관리자 계정 관리 (AdminMemberController, 담당: HoonJang)
 * - /admin/notices : 공지사항 관리 (AdminNoticeController, 담당: DoYo)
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
}