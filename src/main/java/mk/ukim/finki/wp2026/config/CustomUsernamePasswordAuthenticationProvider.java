package mk.ukim.finki.wp2026.config;

import mk.ukim.finki.wp2026.service.UserService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Checks the username and password from the login form (POST /login) against the users table
@Component
public class CustomUsernamePasswordAuthenticationProvider implements AuthenticationProvider {
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public CustomUsernamePasswordAuthenticationProvider(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        // What the user typed in the login form
        String username = authentication.getName();
        String password = authentication.getCredentials().toString();

        if (username.isBlank() || password.isBlank()) {
            throw new BadCredentialsException("Empty credentials!");
        }

        // Throws UsernameNotFoundException if there is no such user
        UserDetails userDetails = this.userService.loadUserByUsername(username);

        // Hash the typed password and compare it with the stored hash
        if (!this.passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new BadCredentialsException("Password is incorrect!");
        }

        // The logged-in user: the User from the database and its roles
        return new UsernamePasswordAuthenticationToken(userDetails, userDetails.getPassword(), userDetails.getAuthorities());
    }

    // This provider handles username + password logins (the token that the login form creates)
    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
