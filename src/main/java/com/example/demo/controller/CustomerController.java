package com.example.demo.controller;


import com.example.demo.dto.CustomerOrderRequest;
import com.example.demo.model.CustomerOrder;
import com.example.demo.model.OrderStatus;
import com.example.demo.model.Product;
import com.example.demo.model.Transaction;
import com.example.demo.repository.ProductRepository;
import com.example.demo.service.CustomerOrderService;
import com.example.demo.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CustomerController {

    private final ProductRepository productRepository;
    private final CustomerOrderService customerOrderService;
    private final TransactionService transactionService;

    // ----- Kundenschnittstellen (Customer) -----

    // 1. Produktliste für den Kunden abrufen
    @GetMapping("/customer/menu")
    public List<Product> getMenu() {
        return productRepository.findAll();
    }

    // 2. Kunde gibt eine neue Bestellung auf
    @PostMapping("/customer/order")
    public CustomerOrder createOrder(@RequestBody CustomerOrderRequest request) {
        return customerOrderService.createNewOrder(request);
    }

    // 3. Kunde fordert die Zahlung an (Benachrichtigung für den Inhaber)
    @PostMapping("/customer/request-payment/{orderId}")
    public String requestPayment(@PathVariable Long orderId) {
        customerOrderService.requestPayment(orderId);
        return "Payment request sent to owner.";
    }

    // ----- Inhaberschnittstellen (Owner) -----

    // 4. Alle Bestellungen abrufen, die bezahlt werden möchten
    @GetMapping("/owner/payment-requests")
    public List<CustomerOrder> getPaymentRequests() {
        return customerOrderService.getOrdersByStatus(OrderStatus.PAYMENT_REQUESTED);
    }

    // 5. Inhaber schließt die Rechnung ab und signiert sie (Verknüpfung mit dem Kassensystem)
    @PostMapping("/owner/settle/{orderId}")
    public Transaction settleOrder(@PathVariable Long orderId,
                                   @RequestParam(defaultValue = "CASH") String paymentMethod) throws Exception {
        return transactionService.settleCustomerOrder(orderId, paymentMethod);
    }
}