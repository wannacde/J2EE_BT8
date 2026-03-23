package com.bookstore.controller;

import com.bookstore.dto.CheckoutForm;
import com.bookstore.model.BookOrder;
import com.bookstore.model.ShoppingCart;
import com.bookstore.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class OrderController {

	private final ShoppingCart shoppingCart;
	private final OrderService orderService;

	public OrderController(ShoppingCart shoppingCart, OrderService orderService) {
		this.shoppingCart = shoppingCart;
		this.orderService = orderService;
	}

	@GetMapping("/orders/checkout")
	public String checkoutPage(Model model) {
		if (shoppingCart.isEmpty()) {
			return "redirect:/cart?empty";
		}
		if (!model.containsAttribute("checkoutForm")) {
			model.addAttribute("checkoutForm", new CheckoutForm());
		}
		model.addAttribute("cart", shoppingCart);
		return "order/checkout";
	}

	@PostMapping("/orders/checkout")
	public String processCheckout(
			@Valid @ModelAttribute("checkoutForm") CheckoutForm checkoutForm,
			BindingResult bindingResult,
			Authentication authentication,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (shoppingCart.isEmpty()) {
			return "redirect:/cart?empty";
		}
		if (bindingResult.hasErrors()) {
			model.addAttribute("cart", shoppingCart);
			return "order/checkout";
		}

		BookOrder order = orderService.checkout(checkoutForm, shoppingCart, authentication.getName());
		shoppingCart.clear();
		redirectAttributes.addFlashAttribute("order", order);
		return "redirect:/orders/success";
	}

	@GetMapping("/orders/success")
	public String successPage(Model model) {
		if (!model.containsAttribute("order")) {
			return "redirect:/books";
		}
		return "order/success";
	}
}