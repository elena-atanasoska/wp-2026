package mk.ukim.finki.wp2026.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class HomeController {

    @GetMapping({"/", "/home"})
    public String getHomePage(Model model) {
        model.addAttribute("bodyContent", "home");
        return "master-template";
    }

    // Shown by Spring Security (exceptionHandling().accessDeniedPage) when the user lacks the role.
    // @RequestMapping, not @GetMapping: Spring Security forwards the original request here,
    // so a forbidden POST (e.g. delete) arrives as a POST.
    @RequestMapping("/access-denied")
    public String getAccessDeniedPage(Model model) {
        model.addAttribute("bodyContent", "access-denied");
        return "master-template";
    }
}
