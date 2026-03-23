package com.bookstore;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.model.Book;
import com.bookstore.model.BookOrder;
import com.bookstore.repository.BookOrderRepository;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.CategoryRepository;
import com.bookstore.repository.OrderDetailRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class BookstoreApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BookRepository bookRepository;

	@Autowired
	private BookOrderRepository bookOrderRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private OrderDetailRepository orderDetailRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void shouldSearchBooksByKeyword() throws Exception {
		MvcResult result = mockMvc.perform(get("/books").param("keyword", "Clean"))
			.andExpect(status().isOk())
			.andReturn();

		String content = result.getResponse().getContentAsString();
		assertThat(content, containsString("Clean Code"));
		assertThat(content, not(containsString("Atomic Habits")));
	}

	@Test
	void shouldPaginateFiveBooksPerPage() throws Exception {
		MvcResult result = mockMvc.perform(get("/books")
			.param("page", "1")
			.param("sort", "asc"))
			.andExpect(status().isOk())
			.andReturn();

		String content = result.getResponse().getContentAsString();
		assertThat(content, containsString("Deep Work"));
		assertThat(content, containsString("Head First Design Patterns"));
		assertThat(content, not(containsString("Atomic Habits")));
		assertThat(content, containsString("Previous"));
		assertThat(content, containsString("Next"));
	}

	@Test
	void shouldSortBooksByPriceAscendingAndDescending() throws Exception {
		String ascendingContent = mockMvc.perform(get("/books")
				.param("sort", "asc")
				.param("page", "0"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertComesBefore(ascendingContent, "Give Me a Ticket to Childhood", "Atomic Habits");

		String descendingContent = mockMvc.perform(get("/books")
				.param("sort", "desc")
				.param("page", "0"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertComesBefore(descendingContent, "Java Concurrency In Practice", "The Lean Startup");
	}

	@Test
	void shouldFilterBooksByCategory() throws Exception {
		Long programmingCategoryId = categoryRepository.findByName("Programming")
			.orElseThrow()
			.getId();

		MvcResult result = mockMvc.perform(get("/books").param("categoryId", programmingCategoryId.toString()))
			.andExpect(status().isOk())
			.andReturn();

		String content = result.getResponse().getContentAsString();
		assertThat(content, containsString("Clean Code"));
		assertThat(content, containsString("Effective Java"));
		assertThat(content, not(containsString("Atomic Habits")));
	}

	@Test
	void shouldAddBookToSessionCartAndShowTotals() throws Exception {
		Book book = findBookByTitle("Atomic Habits");
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/add")
				.session(session)
				.with(csrf())
				.param("bookId", book.getId().toString())
				.param("quantity", "2")
				.param("redirectUrl", "/books"))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/books"));

		MvcResult cartResult = mockMvc.perform(get("/cart").session(session))
			.andExpect(status().isOk())
			.andReturn();

		String content = cartResult.getResponse().getContentAsString();
		assertThat(content, containsString("Atomic Habits"));
		assertThat(content, containsString("198,000 VND"));
		assertThat(content, containsString("value=\"2\""));
	}

	@Test
	void shouldCreateOrderDetailsAndTotalWhenCheckout() throws Exception {
		Book atomicHabits = findBookByTitle("Atomic Habits");
		Book cleanCode = findBookByTitle("Clean Code");
		MockHttpSession session = new MockHttpSession();
		long initialOrderCount = bookOrderRepository.count();

		mockMvc.perform(post("/cart/add")
				.session(session)
				.with(csrf())
				.param("bookId", atomicHabits.getId().toString())
				.param("quantity", "2")
				.param("redirectUrl", "/books"))
			.andExpect(status().is3xxRedirection());

		mockMvc.perform(post("/cart/add")
				.session(session)
				.with(csrf())
				.param("bookId", cleanCode.getId().toString())
				.param("quantity", "1")
				.param("redirectUrl", "/books"))
			.andExpect(status().is3xxRedirection());

		mockMvc.perform(post("/orders/checkout")
				.session(session)
				.with(user("user").roles("USER"))
				.with(csrf())
				.param("customerName", "Nguyen Van A")
				.param("address", "123 Duong ABC"))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/orders/success"));

		assertEquals(initialOrderCount + 1, bookOrderRepository.count());

		BookOrder savedOrder = bookOrderRepository.findAll().stream()
			.max(Comparator.comparing(BookOrder::getId))
			.orElseThrow();

		assertNotNull(savedOrder.getCreatedAt());
		assertEquals("Nguyen Van A", savedOrder.getCustomerName());
		assertEquals("123 Duong ABC", savedOrder.getAddress());
		assertEquals("user", savedOrder.getUsername());
		assertEquals(0, savedOrder.getTotalAmount().compareTo(new BigDecimal("318000")));
		assertEquals(2, orderDetailRepository.countByOrderId(savedOrder.getId()));
	}

	private void assertComesBefore(String content, String first, String second) {
		int firstIndex = content.indexOf(first);
		int secondIndex = content.indexOf(second);
		assertTrue(firstIndex >= 0, "Expected to find: " + first);
		assertTrue(secondIndex >= 0, "Expected to find: " + second);
		assertFalse(firstIndex > secondIndex, () -> first + " should appear before " + second);
	}

	private Book findBookByTitle(String title) {
		return bookRepository.findAll().stream()
			.filter(book -> title.equals(book.getTitle()))
			.findFirst()
			.orElseThrow();
	}

}
