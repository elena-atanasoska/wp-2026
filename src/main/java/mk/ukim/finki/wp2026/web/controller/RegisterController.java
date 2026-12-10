package mk.ukim.finki.wp2026.web.controller;

import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.model.enums.Role;
import mk.ukim.finki.wp2026.model.exceptions.PasswordsDoNotMatchException;
import mk.ukim.finki.wp2026.model.exceptions.UsernameAlreadyExistsException;
import mk.ukim.finki.wp2026.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/register")
public class RegisterController {
    private final UserService userService;

    public RegisterController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String getRegisterPage(Model model) {
        model.addAttribute("bodyContent", "register");
        return "master-template";
    }

    @PostMapping
    public String register(@RequestParam String name,
                           @RequestParam String surname,
                           @RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String repeatPassword,
                           Model model) {
        try {
            // Every new user gets the USER role. Users don't choose their own role (anyone could pick ADMIN).
            this.userService.register(username, password, repeatPassword, name, surname, Role.ROLE_USER);
        } catch (InvalidArgumentsException | PasswordsDoNotMatchException | UsernameAlreadyExistsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("bodyContent", "register");
            return "master-template";
        }

        return "redirect:/login?registered";
    }
}
