package com.bookstore.controller;

import com.bookstore.model.Book;
import com.bookstore.model.ShoppingCart;
import com.bookstore.service.BookService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class BookController {

	private final BookService bookService;
	private final ShoppingCart shoppingCart;

	public BookController(BookService bookService, ShoppingCart shoppingCart) {
		this.bookService = bookService;
		this.shoppingCart = shoppingCart;
	}

	@GetMapping("/books")
	public String listBooks(
			@RequestParam(defaultValue = "") String keyword,
			@RequestParam(required = false) Long categoryId,
			@RequestParam(defaultValue = "asc") String sort,
			@RequestParam(defaultValue = "0") int page,
			Model model,
			HttpServletRequest request) {
		Page<Book> bookPage = bookService.findBooks(keyword, categoryId, sort, page, 5);

		model.addAttribute("bookPage", bookPage);
		model.addAttribute("books", bookPage.getContent());
		model.addAttribute("categories", bookService.findAllCategories());
		model.addAttribute("keyword", keyword);
		model.addAttribute("selectedCategoryId", categoryId);
		model.addAttribute("sort", sort);
		model.addAttribute("cartCount", shoppingCart.getTotalQuantity());
		model.addAttribute("currentUrl", buildCurrentUrl(request));
		return "books/list";
	}

	private String buildCurrentUrl(HttpServletRequest request) {
		String query = request.getQueryString();
		return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
	}
}