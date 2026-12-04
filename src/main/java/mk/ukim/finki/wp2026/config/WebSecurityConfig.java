package mk.ukim.finki.wp2026.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
// Turns on @PreAuthorize on controller (and service) methods
@EnableMethodSecurity
public class WebSecurityConfig {
    private final PasswordEncoder passwordEncoder;

    public WebSecurityConfig(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    // Which URLs are public, which need a login, and how login and logout work
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF protection is off to keep this exercise simple (logout link, H2 console, REST API).
                // See "CSRF" in Exercise8.md before using this in a real application.
                .csrf(AbstractHttpConfigurer::disable)
                // The H2 console is shown in frames from our own site
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                )
                // The rules are checked from top to bottom, the first one that matches wins
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/", "/home", "/register", "/error").permitAll()
                        .requestMatchers("/h2/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                // Spring Security checks the username and password sent with POST /login.
                // Our LoginController only shows the page (GET /login).
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll()
                        .failureUrl("/login?error")
                        .defaultSuccessUrl("/products", true)
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .clearAuthentication(true)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessUrl("/login?logout")
                )
                // A logged-in user without the right role (403) sees our page instead of the default error page
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedPage("/access-denied")
                );

        return http.build();
    }

    // The users who can log in, kept in memory. The passwords are stored as BCrypt hashes.
    // The same usernames exist in the users table (DataHolder), because the shopping cart belongs to a User.
    @Bean
    public UserDetailsService userDetailsService() {
        UserDetails elena = User.builder()
                .username("elena.atanasoska")
                .password(this.passwordEncoder.encode("ea"))
                .roles("USER")
                .build();
        UserDetails darko = User.builder()
                .username("darko.sasanski")
                .password(this.passwordEncoder.encode("ds"))
                .roles("USER")
                .build();
        UserDetails bojana = User.builder()
                .username("bojana.marojevikj")
                .password(this.passwordEncoder.encode("bm"))
                .roles("USER")
                .build();
        UserDetails admin = User.builder()
                .username("admin")
                .password(this.passwordEncoder.encode("admin"))
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(elena, darko, bojana, admin);
    }
}
