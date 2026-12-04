package mk.ukim.finki.wp2026;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
@ServletComponentScan
public class Wp2026Application {

    public static void main(String[] args) {
        SpringApplication.run(Wp2026Application.class, args);
    }

    // Hashes passwords with BCrypt (strength 10 = 2^10 rounds). Used by WebSecurityConfig for the users.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
