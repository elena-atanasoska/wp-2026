package mk.ukim.finki.wp2026.web.controller;

import mk.ukim.finki.wp2026.model.Category;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.service.CategoryService;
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
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String getCategoryPage(@RequestParam(required = false) String search, Model model) {
        List<Category> categories;
        if (search != null && !search.isBlank()) {
            categories = this.categoryService.searchCategories(search);
        } else {
            categories = this.categoryService.listCategories();
        }

        model.addAttribute("categories", categories);
        model.addAttribute("search", search);
        model.addAttribute("bodyContent", "categories");
        return "master-template";
    }

    @GetMapping("/add-form")
    @PreAuthorize("hasRole('ADMIN')")
    public String getAddCategoryPage(Model model) {
        model.addAttribute("bodyContent", "category-form");
        return "master-template";
    }

    @GetMapping("/edit-form/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String getEditCategoryPage(@PathVariable Long id, Model model) {
        model.addAttribute("category", this.categoryService.findById(id));
        model.addAttribute("bodyContent", "category-form");
        return "master-template";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String createCategory(@RequestParam String name,
                                 @RequestParam String description,
                                 Model model) {
        try {
            this.categoryService.create(name, description);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("bodyContent", "category-form");
            return "master-template";
        }

        return "redirect:/categories";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String updateCategory(@PathVariable Long id,
                                 @RequestParam String name,
                                 @RequestParam String description,
                                 Model model) {
        try {
            this.categoryService.update(id, name, description);
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("category", this.categoryService.findById(id));
            model.addAttribute("bodyContent", "category-form");
            return "master-template";
        }

        return "redirect:/categories";
    }

    @PostMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteCategory(@PathVariable Long id) {
        this.categoryService.delete(id);
        return "redirect:/categories";
    }
}
