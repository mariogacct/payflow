package com.marioher.payflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.marioher.payflow.domain.Payment;

/**
 * Spring Data access for {@link Payment} rows in MySQL.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
