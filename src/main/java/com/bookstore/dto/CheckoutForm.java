package com.bookstore.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutForm {

	@NotBlank(message = "Please enter the recipient name")
	private String customerName;

	@NotBlank(message = "Please enter the shipping address")
	private String address;
}