package com.tripready.domain.travel.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class maincontroller {

    // 메인 페이지
    @GetMapping({"/", "/maintravel"})
    public String map() {
        return "travel/maintravel";
    }

}
