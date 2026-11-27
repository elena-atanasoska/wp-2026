package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.Manufacturer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ManufacturerRepository extends JpaRepository<Manufacturer, Long> {
    Optional<Manufacturer> findByName(String name);

    List<Manufacturer> findAllByNameContainingIgnoreCaseOrAddressContainingIgnoreCase(String name, String address);
}
