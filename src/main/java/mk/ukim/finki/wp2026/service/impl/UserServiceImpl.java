package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.Role;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.model.exceptions.PasswordsDoNotMatchException;
import mk.ukim.finki.wp2026.model.exceptions.UserNotFoundException;
import mk.ukim.finki.wp2026.model.exceptions.UsernameAlreadyExistsException;
import mk.ukim.finki.wp2026.repository.UserRepository;
import mk.ukim.finki.wp2026.service.UserService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User findByUsername(String username) {
        return this.userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UserNotFoundException(username));
    }

    @Override
    public User register(String username, String password, String repeatPassword, String name, String surname, Role role) {
        // Business logic rule: none of the fields can be null or empty
        if (username == null || username.isBlank() ||
                password == null || password.isBlank() ||
                repeatPassword == null || repeatPassword.isBlank() ||
                name == null || name.isBlank() ||
                surname == null || surname.isBlank()
        ) {
            throw new InvalidArgumentsException();
        }

        // Business logic rule: password and repeatPassword must match
        if (!password.equals(repeatPassword)) {
            throw new PasswordsDoNotMatchException();
        }

        // Business logic rule: the username must be free (we log in case-insensitive, so check it the same way)
        if (this.userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new UsernameAlreadyExistsException(username);
        }

        // Store the BCrypt hash, never the password itself
        return this.userRepository.save(new User(username, this.passwordEncoder.encode(password), name, surname, role));
    }

    // The user from the users table. User implements UserDetails, so we can return it directly.
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return this.userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
