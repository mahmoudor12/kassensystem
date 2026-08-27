package com.example.demo.repository;

import com.example.demo.model.CustomerOrder;
import com.example.demo.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder,Long> {
    List<CustomerOrder> findByStatus(OrderStatus status);
    List<CustomerOrder> findByTableIdAndStatus(Long tableId, OrderStatus status);

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();
}
