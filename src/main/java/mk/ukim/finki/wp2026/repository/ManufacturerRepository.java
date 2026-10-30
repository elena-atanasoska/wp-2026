package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.Manufacturer;

import java.util.List;
import java.util.Optional;

public interface ManufacturerRepository {
    Manufacturer save(Manufacturer manufacturer);

    List<Manufacturer> findAll();

    Optional<Manufacturer> findById(Long id);

    List<Manufacturer> search(String text);

    void delete(Long id);
}
