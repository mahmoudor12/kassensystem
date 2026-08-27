package com.example.demo.service;

import com.example.demo.dto.CustomerOrderRequest;
import com.example.demo.model.*;
import com.example.demo.repository.CafeTableRepository;
import com.example.demo.repository.CustomerOrderRepository;
import com.example.demo.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerOrderService {

    private final CustomerOrderRepository orderRepository;
    private final CafeTableRepository tableRepository;
    private final ProductRepository productRepository;

    // 1. Einen neuen Kundenauftrag erstellen
    @Transactional
    public CustomerOrder createNewOrder(CustomerOrderRequest request) {
        // Überprüfung, ob der Tisch existiert
        CafeTable table = tableRepository.findById(request.getTableId())
                .orElseThrow(() -> new RuntimeException("Tisch nicht gefunden"));

        // Auftrag erstellen
        CustomerOrder order = new CustomerOrder();
        order.setTableId(table.getId());
        order.setCreatedAt(LocalDateTime.now());
        order.setStatus(OrderStatus.NEW);

        // Artikel umwandeln
        List<OrderItem> orderItems = new ArrayList<>();
        for (var itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Produkt nicht gefunden: " + itemReq.getProductId()));

            OrderItem item = new OrderItem();
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setQuantity(itemReq.getQuantity());
            item.setUnitNetPrice(product.getNetPrice()); // Aktuellen Preis übernehmen
            TaxType taxType = (itemReq.getTaxType() != null) ? itemReq.getTaxType() : product.getDefaultTaxType();
            item.setAppliedTaxType(taxType);
            orderItems.add(item);
        }
        order.setItems(orderItems);

        // Tisch-Status auf "belegt" setzen
        table.setOccupied(true);
        tableRepository.save(table);

        log.info("✅ Neuer Kundenauftrag für Tisch {} erstellt", table.getTableNumber());
        return orderRepository.save(order);
    }

    // 2. Kunde fordert die Rechnung an (Statusänderung zu PAYMENT_REQUESTED)
    @Transactional
    public void requestPayment(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Auftrag nicht gefunden"));
        order.setStatus(OrderStatus.PAYMENT_REQUESTED);
        orderRepository.save(order);
        log.info("💰 Tisch {} hat die Zahlung für Auftrag {} angefordert", order.getTableId(), orderId);
    }

    // 3. Alle Aufträge nach Status abrufen (für den Inhaber)
    public List<CustomerOrder> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    // 4. Offenen Auftrag für einen bestimmten Tisch abrufen
    public CustomerOrder getActiveOrderForTable(Long tableId) {
        return orderRepository.findByTableIdAndStatus(tableId, OrderStatus.PAYMENT_REQUESTED)
                .stream().findFirst().orElse(null);
    }

    public List<CustomerOrder> findAll(){

            return orderRepository.findAllByOrderByCreatedAtDesc();

    }
}