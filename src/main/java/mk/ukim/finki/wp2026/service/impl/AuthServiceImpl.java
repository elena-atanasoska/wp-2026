package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.model.exceptions.InvalidUserCredentialsException;
import mk.ukim.finki.wp2026.repository.UserRepository;
import mk.ukim.finki.wp2026.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {
    // Dependency injection of UserRepository
    private final UserRepository userRepository;

    public AuthServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User login(String username, String password) {
        // Business logic rule: username and password cannot be null or empty
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new InvalidArgumentsException();
        }

        // Find the user by username (case-insensitive) and password, or throw an exception if not found
        return this.userRepository.findByUsernameIgnoreCaseAndPassword(username, password).orElseThrow(InvalidUserCredentialsException::new);
    }
}
