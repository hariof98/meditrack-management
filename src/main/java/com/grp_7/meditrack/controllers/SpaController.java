package com.grp_7.meditrack.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({
            "/",
            "/login",
            "/dashboard",
            "/patients",
            "/patients/**",
            "/visits",
            "/visits/**",
            "/prescriptions",
            "/prescriptions/**",
            "/users",
            "/audit"
    })
    public String spa() {
        return "forward:/app.html";
    }
}
