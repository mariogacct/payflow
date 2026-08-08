package com.marioher.payflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.marioher.payflow.domain.Payment;
import com.marioher.payflow.domain.PaymentStatus;
import com.marioher.payflow.event.PaymentStatusChangedEvent;
import com.marioher.payflow.model.CreatePaymentRequest;
import com.marioher.payflow.repository.PaymentRepository;

/**
 * Unit tests for payment create/get/update rules and MQ notify behavior.
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentStatusNotifier paymentStatusNotifier;

	@InjectMocks
	private PaymentService paymentService;

	private Payment existingPayment;

	@BeforeEach
	void setUp() {
		existingPayment = payment("Consulting", PaymentStatus.PENDING);
	}

	@Test
	void testCreate_withValidRequest_returnsPersistedPayment() {
		CreatePaymentRequest request = createRequest(PaymentStatus.PENDING);
		when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
			Payment payment = invocation.getArgument(0);
			return Payment.builder()
					.id(1L)
					.concept(payment.getConcept())
					.quantity(payment.getQuantity())
					.payer(payment.getPayer())
					.payee(payment.getPayee())
					.amount(payment.getAmount())
					.status(payment.getStatus())
					.build();
		});

		Payment created = paymentService.create(request);

		assertThat(created.getId()).isEqualTo(1L);
		assertThat(created.getConcept()).isEqualTo("Consulting");
		assertThat(created.getQuantity()).isEqualTo(1);
		assertThat(created.getPayer()).isEqualTo("Alice");
		assertThat(created.getPayee()).isEqualTo("Bob");
		assertThat(created.getAmount()).isEqualByComparingTo("1500.00");
		assertThat(created.getStatus()).isEqualTo(PaymentStatus.PENDING);
		verify(paymentRepository).save(any(Payment.class));
	}

	@Test
	void testGetStatus_withExistingId_returnsStatus() {
		when(paymentRepository.findById(1L)).thenReturn(Optional.of(existingPayment));

		PaymentStatus status = paymentService.getStatus(1L);

		assertThat(status).isEqualTo(PaymentStatus.PENDING);
	}

	@Test
	void testGetStatus_withUnknownId_throwsNotFound() {
		when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> paymentService.getStatus(99L))
				.isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("Payment not found: 99");
	}

	@Test
	void testUpdateStatus_withExistingId_withDifferentStatus_returnsUpdatedPayment() {
		when(paymentRepository.findById(1L)).thenReturn(Optional.of(existingPayment));
		when(paymentRepository.save(existingPayment)).thenReturn(existingPayment);

		Payment updated = paymentService.updateStatus(1L, PaymentStatus.COMPLETED);

		assertThat(updated.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
		verify(paymentRepository).save(existingPayment);
	}

	@Test
	void testUpdateStatus_withExistingId_withDifferentStatus_notifiesMq() {
		when(paymentRepository.findById(1L)).thenReturn(Optional.of(existingPayment));
		when(paymentRepository.save(existingPayment)).thenReturn(existingPayment);

		paymentService.updateStatus(1L, PaymentStatus.COMPLETED);

		ArgumentCaptor<PaymentStatusChangedEvent> eventCaptor =
				ArgumentCaptor.forClass(PaymentStatusChangedEvent.class);
		verify(paymentStatusNotifier).notify(eventCaptor.capture());
		PaymentStatusChangedEvent event = eventCaptor.getValue();
		assertThat(event.paymentId()).isEqualTo(1L);
		assertThat(event.previousStatus()).isEqualTo(PaymentStatus.PENDING);
		assertThat(event.newStatus()).isEqualTo(PaymentStatus.COMPLETED);
		assertThat(event.occurredAt()).isNotNull();
	}

	@Test
	void testUpdateStatus_withExistingId_withSameStatus_returnsPaymentWithoutNotify() {
		when(paymentRepository.findById(1L)).thenReturn(Optional.of(existingPayment));

		Payment updated = paymentService.updateStatus(1L, PaymentStatus.PENDING);

		assertThat(updated.getStatus()).isEqualTo(PaymentStatus.PENDING);
		verify(paymentRepository, never()).save(any());
		verify(paymentStatusNotifier, never()).notify(any());
	}

	@Test
	void testUpdateStatus_withUnknownId_throwsNotFound() {
		when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> paymentService.updateStatus(99L, PaymentStatus.FAILED))
				.isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("Payment not found: 99");
		verify(paymentStatusNotifier, never()).notify(any());
	}

	private static CreatePaymentRequest createRequest(PaymentStatus status) {
		return new CreatePaymentRequest(
				"Consulting",
				1,
				"Alice",
				"Bob",
				new BigDecimal("1500.00"),
				status);
	}

	private static Payment payment(String concept, PaymentStatus status) {
		return Payment.builder()
				.id(1L)
				.concept(concept)
				.quantity(1)
				.payer("Alice")
				.payee("Bob")
				.amount(new BigDecimal("1500.00"))
				.status(status)
				.build();
	}
}
