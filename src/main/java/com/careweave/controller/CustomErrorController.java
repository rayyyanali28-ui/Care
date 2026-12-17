package com.careweave.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/error")
public class CustomErrorController {

    @GetMapping("/403")
    public String forbidden(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Restricted");
        model.addAttribute("errorMessage", "You do not have permission to view this family workspace or role-protected page.");
        return "error/403";
    }

    @GetMapping("/404")
    public String notFound(Model model) {
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorTitle", "Page Not Found");
        model.addAttribute("errorMessage", "The CareWeave page or record you requested does not exist.");
        return "error/404";
    }
}
