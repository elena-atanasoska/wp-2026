package mk.ukim.finki.wp2026.service;

import mk.ukim.finki.wp2026.model.User;

public interface AuthService {
    User login(String username, String password);
}
