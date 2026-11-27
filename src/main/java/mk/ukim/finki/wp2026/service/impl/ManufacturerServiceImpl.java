package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.model.exceptions.ManufacturerNotFoundException;
import mk.ukim.finki.wp2026.repository.ManufacturerRepository;
import mk.ukim.finki.wp2026.service.ManufacturerService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ManufacturerServiceImpl implements ManufacturerService {
    private final ManufacturerRepository manufacturerRepository;

    public ManufacturerServiceImpl(ManufacturerRepository manufacturerRepository) {
        this.manufacturerRepository = manufacturerRepository;
    }

    @Override
    public List<Manufacturer> listManufacturers() {
        return this.manufacturerRepository.findAll();
    }

    @Override
    public Manufacturer findById(Long id) {
        return this.manufacturerRepository.findById(id)
                .orElseThrow(() -> new ManufacturerNotFoundException(id));
    }

    @Override
    public Manufacturer create(String name, String address) {
        if (name == null || name.isBlank() || address == null || address.isBlank()) {
            throw new InvalidArgumentsException();
        }

        Manufacturer manufacturer = new Manufacturer(name, address);

        return this.manufacturerRepository.save(manufacturer);
    }

    @Override
    public Manufacturer update(Long id, String name, String address) {
        if (name == null || name.isBlank() || address == null || address.isBlank()) {
            throw new InvalidArgumentsException();
        }

        Manufacturer manufacturer = findById(id);
        manufacturer.setName(name);
        manufacturer.setAddress(address);

        return this.manufacturerRepository.save(manufacturer);
    }

    @Override
    public void delete(Long id) {
        this.manufacturerRepository.deleteById(id);
    }

    @Override
    public List<Manufacturer> searchManufacturers(String text) {
        return this.manufacturerRepository.findAllByNameContainingIgnoreCaseOrAddressContainingIgnoreCase(text, text);
    }
}
