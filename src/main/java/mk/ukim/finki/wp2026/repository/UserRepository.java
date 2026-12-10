package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUsernameAndPassword(String username, String password);

    // JPQL: works with the entity (User) and its fields, not with the table (users) and its columns
    @Query("select u from User u where lower(u.username) = lower(:username) and u.password = :password")
    Optional<User> findByUsernameIgnoreCaseAndPassword(@Param("username") String username,
                                                       @Param("password") String password);

    Optional<User> findByUsernameIgnoreCase(String username);
}
