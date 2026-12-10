package mk.ukim.finki.wp2026.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;
import mk.ukim.finki.wp2026.model.enums.Role;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

// Our User is now also a Spring Security user (UserDetails).
// getUsername() and getPassword() come from Lombok (@Data).
@Data
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User implements UserDetails {
    @Id
    private String username;

    // A BCrypt hash, never the password itself.
    // @JsonIgnore: the REST API returns products with their owner, and the hash must not be in the JSON.
    @JsonIgnore
    private String password;

    private String name;

    private String surname;

    // Stored as text (ROLE_USER), not as a number.
    // @ColumnDefault lets "update" add the column to a table that already has rows (prod).
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ROLE_USER'")
    private Role role;

    public User(String username, String password, String name, String surname, Role role) {
        this.username = username;
        this.password = password;
        this.name = name;
        this.surname = surname;
        this.role = role;
    }

    // The roles of the user. We have one role per user.
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(role);
    }
}
