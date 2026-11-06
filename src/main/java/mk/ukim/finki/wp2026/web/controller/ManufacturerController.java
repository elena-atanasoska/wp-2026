package mk.ukim.finki.wp2026.web.controller;

import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.service.ManufacturerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/manufacturers")
public class ManufacturerController {
    private final ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public String getManufacturerPage(Model model) {
        model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
        return "manufacturers";
    }

    @GetMapping("/add-form")
    public String getAddManufacturerPage() {
        return "manufacturer-form";
    }

    @GetMapping("/edit-form/{id}")
    public String getEditManufacturerPage(@PathVariable Long id, Model model) {
        model.addAttribute("manufacturer", this.manufacturerService.findById(id));
        return "manufacturer-form";
    }

    @PostMapping
    public String createManufacturer(@RequestParam String name,
                                     @RequestParam String address,
                                     Model model) {
        try {
            this.manufacturerService.create(name, address);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            return "manufacturer-form";
        }

        return "redirect:/manufacturers";
    }

    @PostMapping("/{id}")
    public String updateManufacturer(@PathVariable Long id,
                                     @RequestParam String name,
                                     @RequestParam String address,
                                     Model model) {
        try {
            this.manufacturerService.update(id, name, address);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("manufacturer", this.manufacturerService.findById(id));
            return "manufacturer-form";
        }

        return "redirect:/manufacturers";
    }

    @PostMapping("/delete/{id}")
    public String deleteManufacturer(@PathVariable Long id) {
        this.manufacturerService.delete(id);
        return "redirect:/manufacturers";
    }
}
