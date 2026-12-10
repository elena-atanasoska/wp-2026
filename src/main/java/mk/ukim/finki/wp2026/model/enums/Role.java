package mk.ukim.finki.wp2026.model.enums;

import org.springframework.security.core.GrantedAuthority;

// A role is a GrantedAuthority: Spring Security asks it for its name with getAuthority().
// The names start with ROLE_, so hasRole('ADMIN') matches ROLE_ADMIN.
public enum Role implements GrantedAuthority {
    ROLE_USER, ROLE_SELLER, ROLE_ADMIN;

    @Override
    public String getAuthority() {
        return name();
    }
}
