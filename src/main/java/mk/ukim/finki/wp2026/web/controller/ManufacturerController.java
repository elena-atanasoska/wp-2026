package mk.ukim.finki.wp2026.web.controller;

import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.service.ManufacturerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/manufacturers")
public class ManufacturerController {
    private final ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public String getManufacturerPage(@RequestParam(required = false) String search, Model model) {
        List<Manufacturer> manufacturers;
        if (search != null && !search.isBlank()) {
            manufacturers = this.manufacturerService.searchManufacturers(search);
        } else {
            manufacturers = this.manufacturerService.listManufacturers();
        }

        model.addAttribute("manufacturers", manufacturers);
        model.addAttribute("search", search);
        model.addAttribute("bodyContent", "manufacturers");
        return "master-template";
    }

    @GetMapping("/add-form")
    @PreAuthorize("hasRole('ADMIN')")
    public String getAddManufacturerPage(Model model) {
        model.addAttribute("bodyContent", "manufacturer-form");
        return "master-template";
    }

    @GetMapping("/edit-form/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String getEditManufacturerPage(@PathVariable Long id, Model model) {
        model.addAttribute("manufacturer", this.manufacturerService.findById(id));
        model.addAttribute("bodyContent", "manufacturer-form");
        return "master-template";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String createManufacturer(@RequestParam String name,
                                     @RequestParam String address,
                                     Model model) {
        try {
            this.manufacturerService.create(name, address);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("bodyContent", "manufacturer-form");
            return "master-template";
        }

        return "redirect:/manufacturers";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String updateManufacturer(@PathVariable Long id,
                                     @RequestParam String name,
                                     @RequestParam String address,
                                     Model model) {
        try {
            this.manufacturerService.update(id, name, address);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("manufacturer", this.manufacturerService.findById(id));
            model.addAttribute("bodyContent", "manufacturer-form");
            return "master-template";
        }

        return "redirect:/manufacturers";
    }

    @PostMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteManufacturer(@PathVariable Long id) {
        this.manufacturerService.delete(id);
        return "redirect:/manufacturers";
    }
}
