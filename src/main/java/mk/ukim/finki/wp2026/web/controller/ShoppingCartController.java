package mk.ukim.finki.wp2026.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp2026.model.ShoppingCart;
import mk.ukim.finki.wp2026.model.exceptions.ProductAlreadyInShoppingCartException;
import mk.ukim.finki.wp2026.service.ShoppingCartService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/shopping-cart")
public class ShoppingCartController {
    private final ShoppingCartService shoppingCartService;

    public ShoppingCartController(ShoppingCartService shoppingCartService) {
        this.shoppingCartService = shoppingCartService;
    }

    @GetMapping
    public String getShoppingCartPage(HttpServletRequest request, Model model) {
        // The logged-in user comes from Spring Security, not from our own "user" session attribute
        String username = request.getRemoteUser();
        ShoppingCart shoppingCart = this.shoppingCartService.getActiveShoppingCart(username);

        model.addAttribute("products", this.shoppingCartService.listAllProductsInShoppingCart(shoppingCart.getId()));
        model.addAttribute("total", this.shoppingCartService.getTotalPrice(shoppingCart.getId()));
        model.addAttribute("bodyContent", "shopping-cart");
        return "master-template";
    }

    @PostMapping("/add-product/{id}")
    public String addProductToShoppingCart(@PathVariable Long id,
                                           HttpServletRequest request,
                                           RedirectAttributes redirectAttributes) {
        String username = request.getRemoteUser();

        try {
            this.shoppingCartService.addProductToShoppingCart(username, id);
        } catch (ProductAlreadyInShoppingCartException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/shopping-cart";
    }
}
