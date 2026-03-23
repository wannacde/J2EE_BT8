package com.bookstore.service;

import com.bookstore.dto.CheckoutForm;
import com.bookstore.model.Book;
import com.bookstore.model.BookOrder;
import com.bookstore.model.CartItem;
import com.bookstore.model.OrderDetail;
import com.bookstore.model.ShoppingCart;
import com.bookstore.repository.BookOrderRepository;
import com.bookstore.repository.BookRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

	private final BookOrderRepository bookOrderRepository;
	private final BookRepository bookRepository;

	public OrderService(BookOrderRepository bookOrderRepository, BookRepository bookRepository) {
		this.bookOrderRepository = bookOrderRepository;
		this.bookRepository = bookRepository;
	}

	@Transactional
	public BookOrder checkout(CheckoutForm form, ShoppingCart shoppingCart, String username) {
		if (shoppingCart.isEmpty()) {
			throw new IllegalStateException("Shopping cart is empty");
		}

		BookOrder order = new BookOrder();
		order.setCustomerName(form.getCustomerName());
		order.setAddress(form.getAddress());
		order.setUsername(username);
		order.setCreatedAt(LocalDateTime.now());
		order.setTotalAmount(shoppingCart.getTotalAmount());

		for (CartItem item : shoppingCart.getItems()) {
			Book book = bookRepository.findById(item.getBookId())
				.orElseThrow(() -> new IllegalArgumentException("Book in cart was not found"));

			OrderDetail detail = new OrderDetail();
			detail.setOrder(order);
			detail.setBook(book);
			detail.setBookTitle(item.getTitle());
			detail.setUnitPrice(item.getPrice());
			detail.setQuantity(item.getQuantity());
			detail.setLineTotal(item.getSubtotal());
			order.getOrderDetails().add(detail);
		}

		return bookOrderRepository.save(order);
	}
}