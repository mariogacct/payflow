package com.marioher.payflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.marioher.payflow.model.CreatePaymentRequest;
import com.marioher.payflow.model.PaymentResponse;
import com.marioher.payflow.model.PaymentStatusResponse;
import com.marioher.payflow.model.UpdateStatusRequest;
import com.marioher.payflow.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST API for registering payments and reading/updating their status.
 */
@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments")
public class PaymentController {

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Register a new payment")
	public PaymentResponse create(@RequestBody CreatePaymentRequest request) {
		return PaymentResponse.from(paymentService.create(request));
	}

	@GetMapping("/{id}/status")
	@Operation(summary = "Get the status of a payment")
	public PaymentStatusResponse getStatus(@PathVariable Long id) {
		return new PaymentStatusResponse(id, paymentService.getStatus(id));
	}

	@PatchMapping("/{id}/status")
	@Operation(summary = "Update the status of a payment")
	public PaymentResponse updateStatus(
			@PathVariable Long id,
			@RequestBody UpdateStatusRequest request) {
		return PaymentResponse.from(paymentService.updateStatus(id, request.status()));
	}
}
