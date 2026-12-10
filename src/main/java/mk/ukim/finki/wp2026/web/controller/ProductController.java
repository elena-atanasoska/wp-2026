package mk.ukim.finki.wp2026.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.dto.ProductForm;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.service.CategoryService;
import mk.ukim.finki.wp2026.service.ManufacturerService;
import mk.ukim.finki.wp2026.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    private final CategoryService categoryService;
    private final ManufacturerService manufacturerService;

    public ProductController(ProductService productService,
                             CategoryService categoryService,
                             ManufacturerService manufacturerService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public String getProductPage(@RequestParam(required = false) String name,
                                 @RequestParam(required = false) Long categoryId,
                                 @RequestParam(required = false) Long manufacturerId,
                                 @RequestParam(required = false) ProductLevel level,
                                 @RequestParam(defaultValue = "1") Integer pageNum,
                                 @RequestParam(defaultValue = "10") Integer pageSize,
                                 Model model) {
        // No if/else: find() ignores the filters that are empty.
        // The user counts pages from 1, Spring Data from 0.
        Page<Product> page = this.productService.find(name, categoryId, manufacturerId, level, pageNum - 1, pageSize);

        model.addAttribute("page", page);

        // The chosen filters, so the form shows them again
        model.addAttribute("name", name);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("manufacturerId", manufacturerId);
        model.addAttribute("level", level);

        // The options for the dropdowns
        model.addAttribute("categories", this.categoryService.listCategories());
        model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
        model.addAttribute("levels", ProductLevel.values());

        model.addAttribute("bodyContent", "products");
        return "master-template";
    }

    // ADMIN and SELLER can add products. The product's owner is the user who adds it.
    @GetMapping("/add-form")
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    public String getAddProductPage(Model model) {
        model.addAttribute("levels", ProductLevel.values());
        model.addAttribute("categories", this.categoryService.listCategories());
        model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
        model.addAttribute("bodyContent", "product-form");
        return "master-template";
    }

    // ADMIN can change every product, a SELLER only their own.
    // @productSecurity is our ProductSecurity bean; #id is the method parameter id; authentication.name is the logged-in user.
    @GetMapping("/edit-form/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public String getEditProductPage(@PathVariable Long id, Model model) {
        model.addAttribute("product", this.productService.findById(id));
        model.addAttribute("levels", ProductLevel.values());
        model.addAttribute("categories", this.categoryService.listCategories());
        model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
        model.addAttribute("bodyContent", "product-form");
        return "master-template";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    public String createProduct(ProductForm form, HttpServletRequest request, Model model) {
        try {
            this.productService.create(form.name(), form.price(), form.quantity(), form.level(),
                    form.categoryId(), form.manufacturerId(), request.getRemoteUser());
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("levels", ProductLevel.values());
            model.addAttribute("categories", this.categoryService.listCategories());
            model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
            model.addAttribute("bodyContent", "product-form");
            return "master-template";
        }

        return "redirect:/products";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public String updateProduct(@PathVariable Long id, ProductForm form, Model model) {
        try {
            this.productService.update(id, form.name(), form.price(), form.quantity(), form.level(),
                    form.categoryId(), form.manufacturerId());
        } catch (InvalidArgumentsException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("product", this.productService.findById(id));
            model.addAttribute("levels", ProductLevel.values());
            model.addAttribute("categories", this.categoryService.listCategories());
            model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
            model.addAttribute("bodyContent", "product-form");
            return "master-template";
        }

        return "redirect:/products";
    }

    @PostMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public String deleteProduct(@PathVariable Long id) {
        this.productService.delete(id);
        return "redirect:/products";
    }

    @PostMapping("/toggle-status/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public String toggleProductStatus(@PathVariable Long id) {
        this.productService.toggleProductStatus(id);
        return "redirect:/products";
    }
}
