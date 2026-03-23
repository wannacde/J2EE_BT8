package com.bookstore.controller;

import com.bookstore.model.ShoppingCart;
import com.bookstore.service.BookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CartController {

	private final ShoppingCart shoppingCart;
	private final BookService bookService;

	public CartController(ShoppingCart shoppingCart, BookService bookService) {
		this.shoppingCart = shoppingCart;
		this.bookService = bookService;
	}

	@PostMapping("/cart/add")
	public String addToCart(
			@RequestParam Long bookId,
			@RequestParam(defaultValue = "1") int quantity,
			@RequestParam(defaultValue = "/books") String redirectUrl) {
		shoppingCart.addBook(bookService.getBookById(bookId), quantity);
		return "redirect:" + redirectUrl;
	}

	@GetMapping("/cart")
	public String viewCart(Model model) {
		model.addAttribute("cart", shoppingCart);
		return "cart/view";
	}

	@PostMapping("/cart/update")
	public String updateQuantity(@RequestParam Long bookId, @RequestParam int quantity) {
		shoppingCart.updateQuantity(bookId, quantity);
		return "redirect:/cart";
	}

	@PostMapping("/cart/remove")
	public String removeItem(@RequestParam Long bookId) {
		shoppingCart.remove(bookId);
		return "redirect:/cart";
	}
}