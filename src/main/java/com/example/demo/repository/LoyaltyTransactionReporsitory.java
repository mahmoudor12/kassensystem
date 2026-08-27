package com.example.demo.repository;

import com.example.demo.model.LoyaltyTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoyaltyTransactionReporsitory extends JpaRepository<LoyaltyTransaction,Long> {
    List<LoyaltyTransaction> findByCustomerIdOrderByTimestampDesc(Long customerId);
}
