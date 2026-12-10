package mk.ukim.finki.wp2026.service;

import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.Role;
import org.springframework.security.core.userdetails.UserDetailsService;

// UserDetailsService has one method, loadUserByUsername: Spring Security calls it to find the user who logs in
public interface UserService extends UserDetailsService {
    User findByUsername(String username);

    User register(String username, String password, String repeatPassword, String name, String surname, Role role);
}
