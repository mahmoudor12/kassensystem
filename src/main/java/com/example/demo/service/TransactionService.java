package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.model.*;
import com.example.demo.model.TaxType;
import com.example.demo.repository.CafeTableRepository;
import com.example.demo.repository.CustomerOrderRepository;
import com.example.demo.repository.ProductRepository;
import com.example.demo.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final CustomerOrderRepository customerOrderRepository;
    private final CafeTableRepository cafeTableRepository;
    private final ProductRepository productRepository;
    private final TransactionRepository transactionRepository;
    private final TaxCalculatorService taxCalculator;
    private final FiskalyService fiskalyService;

    // Diese Funktion berechnet den Warenkorb (gibt die Summen zurück, ohne zu speichern)
    public CartResponse calculateCart(CartRequest request) {
        BigDecimal totalNet = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;

        for (CartItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            // Bestimmung des Steuertyps: Entweder vom Benutzer gesendet oder der Standardwert
            TaxType taxType = (itemReq.getTaxType() != null) ? itemReq.getTaxType() : product.getDefaultTaxType();

            BigDecimal quantityDecimal = BigDecimal.valueOf(itemReq.getQuantity());
            BigDecimal net = BigDecimal.valueOf(product.getNetPrice()).multiply(quantityDecimal);
            BigDecimal tax = taxCalculator.calculateTaxOnly(BigDecimal.valueOf(product.getNetPrice()), itemReq.getQuantity(), taxType);

            totalNet = totalNet.add(net);
            totalTax = totalTax.add(tax);
        }

        BigDecimal totalGross = totalNet.add(totalTax);
        return new CartResponse(totalNet, totalTax, totalGross);
    }

    // Diese Funktion speichert die Transaktion offiziell inkl. TSE-Signierung
    @Transactional
    public Transaction finalizeTransaction(FinalizeRequest request) throws Exception {
        // 1. Daten wie zuvor berechnen
        CartResponse calculated = calculateCart(request.getCartRequest());

        // 2. Erstellen des Transaction-Objekts
        Transaction transaction = new Transaction();
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setTotalNet(calculated.getTotalNet());
        transaction.setTotalTax(calculated.getTotalTax());
        transaction.setTotalGross(calculated.getTotalGross());
        transaction.setPaymentMethod(request.getPaymentMethod());

        // 3. Erstellen der Artikeldetails
        List<TransactionItem> items = new ArrayList<>();
        for (CartItemRequest itemReq : request.getCartRequest().getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            TransactionItem item = new TransactionItem();
            item.setProductName(product.getName());
            item.setQuantity(itemReq.getQuantity());
            item.setUnitNetPrice(BigDecimal.valueOf(product.getNetPrice()));
            item.setAppliedTaxType(itemReq.getTaxType() != null ? itemReq.getTaxType() : product.getDefaultTaxType());
            item.setTotalItemGross(taxCalculator.calculateGross(BigDecimal.valueOf(product.getNetPrice()), itemReq.getQuantity(), item.getAppliedTaxType()));
            items.add(item);
        }
        transaction.setItems(items);

        // 4. TSE-Signierung über Fiskaly durchführen
        String transactionId = UUID.randomUUID().toString(); // Eindeutige Transaktions-ID
        String tseSignature = fiskalyService.signTransaction(transactionId, transaction.getTotalGross());
        transaction.setTseSignature(tseSignature);

        // 5. Hier wird die Transaktion in der Datenbank gespeichert
        return transactionRepository.save(transaction);
    }
    // ... (restlicher Code)

    // Kundenauftrag abrechnen und in eine offizielle Rechnung umwandeln
    @Transactional
    public Transaction settleCustomerOrder(Long orderId, String paymentMethod) throws Exception {
        // 1. Kundenauftrag abrufen
        CustomerOrder customerOrder = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Kundenauftrag nicht gefunden"));

        // 2. Sicherstellen, dass der Kunde die Zahlung bereits angefordert hat
        if (customerOrder.getStatus() != OrderStatus.PAYMENT_REQUESTED) {
            throw new RuntimeException("Für diesen Auftrag wurde noch keine Zahlung angefordert.");
        }

        // 3. Kundenauftrag in ein CartRequest umwandeln (gleiche Struktur wie POS)
        CartRequest cartRequest = new CartRequest();
        List<CartItemRequest> cartItems = new ArrayList<>();

        for (OrderItem item : customerOrder.getItems()) {
            CartItemRequest req = new CartItemRequest();
            req.setProductId(item.getProductId());
            req.setQuantity(item.getQuantity());
            // Hier nutzen wir den String-Wert aus der DB und konvertieren ihn in den Enum
            String appliedTax = String.valueOf(item.getAppliedTaxType());
            TaxType taxType = (appliedTax != null)
                    ? TaxType.valueOf(appliedTax.toUpperCase())
                    : TaxType.NORMAL;

            req.setTaxType(taxType);
            cartItems.add(req);
        }
        cartRequest.setItems(cartItems);

        // 4. FinalizeRequest erstellen und die ursprüngliche Rechnungslogik aufrufen
        FinalizeRequest finalizeRequest = new FinalizeRequest();
        finalizeRequest.setCartRequest(cartRequest);
        finalizeRequest.setPaymentMethod(paymentMethod);

        // Hier empfangen wir das Transaction-Objekt
        Transaction transaction = this.finalizeTransaction(finalizeRequest);

        // 5. Kundenauftragsstatus auf PAID setzen und den Tisch freigeben
        customerOrder.setStatus(OrderStatus.PAID);
        customerOrderRepository.save(customerOrder);

        CafeTable table = cafeTableRepository.findById(customerOrder.getTableId())
                .orElseThrow(() -> new RuntimeException("Tisch nicht gefunden"));
        table.setOccupied(false);
        cafeTableRepository.save(table);

        log.info("✅ Kundenauftrag {} wurde abgerechnet und in eine Transaktion umgewandelt.", orderId);

        // Rückgabe des korrekten Typs (Transaction)
        return transaction;
    }
}