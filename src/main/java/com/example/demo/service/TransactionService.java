package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.model.*;
import com.example.demo.model.TaxType;
import com.example.demo.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final CustomerRepository customerRepository;
    private final LoyaltyTransactionReporsitory loyaltyTransactionRepository;
    private final ReceiptPrinterService receiptPrinterService; // ← Neu!

    // ─── Warenkorb berechnen ────────────────────────────────────────────
    public CartResponse calculateCart(CartRequest request) {
        BigDecimal totalNet = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            return new CartResponse(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        for (CartItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + itemReq.getProductId()));

            TaxType taxType = (itemReq.getTaxType() != null) ? itemReq.getTaxType() : product.getDefaultTaxType();
            BigDecimal net = BigDecimal.valueOf(product.getNetPrice()).multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            BigDecimal tax = taxCalculator.calculateTaxOnly(BigDecimal.valueOf(product.getNetPrice()), itemReq.getQuantity(), taxType);

            totalNet = totalNet.add(net);
            totalTax = totalTax.add(tax);
        }
        BigDecimal totalGross = totalNet.add(totalTax);
        return new CartResponse(totalNet, totalTax, totalGross);
    }

    // ─── Transaktion finalisieren (inkl. TSE & Beleg) ────────────────────
    @Transactional
    public ReceiptDto finalizeTransaction(FinalizeRequest request) throws Exception {
        // 1. CartRequest absichern
        CartRequest cartRequest = request.getCartRequest();
        if (cartRequest == null) {
            cartRequest = new CartRequest();
            cartRequest.setItems(new ArrayList<>());
        }
        if (cartRequest.getItems() == null) {
            cartRequest.setItems(new ArrayList<>());
        }

        if (cartRequest.getItems().isEmpty()) {
            throw new IllegalArgumentException("Warenkorb ist leer – keine Transaktion möglich.");
        }

        // 2. Berechnen
        CartResponse calculated = calculateCart(cartRequest);

        // 3. Transaktion erstellen
        Transaction transaction = new Transaction();
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setTotalNet(calculated.getTotalNet());
        transaction.setTotalTax(calculated.getTotalTax());
        transaction.setTotalGross(calculated.getTotalGross());
        transaction.setPaymentMethod(request.getPaymentMethod());

        // 4. Items erstellen
        List<TransactionItem> items = new ArrayList<>();
        for (CartItemRequest itemReq : cartRequest.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + itemReq.getProductId()));

            TransactionItem item = new TransactionItem();
            item.setProductName(product.getName());
            item.setQuantity(itemReq.getQuantity());
            item.setUnitNetPrice(BigDecimal.valueOf(product.getNetPrice()));
            item.setAppliedTaxType(itemReq.getTaxType() != null ? itemReq.getTaxType() : product.getDefaultTaxType());
            item.setTotalItemGross(taxCalculator.calculateGross(
                    BigDecimal.valueOf(product.getNetPrice()),
                    itemReq.getQuantity(),
                    item.getAppliedTaxType()
            ));
            items.add(item);
        }
        transaction.setItems(items);

        // 5. Kunde & Treuepunkte
        Customer customer = null;
        if (request.getCustomerEmail() != null && !request.getCustomerEmail().isBlank()) {
            customer = customerRepository.findByEmail(request.getCustomerEmail()).orElse(null);
        }

        if (customer != null) {
            // Punkte einlösen
            if (request.isUseLoyaltyPoints() && customer.getLoyaltyPoints() >= 10) {
                double maxDiscount = Math.min(customer.getLoyaltyPoints() / 10.0, transaction.getTotalGross().doubleValue());
                double discount = Math.floor(maxDiscount * 10) / 10.0;
                int pointsUsed = (int) (discount * 10);

                if (discount > 0) {
                    transaction.setTotalGross(transaction.getTotalGross().subtract(BigDecimal.valueOf(discount)));
                    customer.setLoyaltyPoints(customer.getLoyaltyPoints() - pointsUsed);

                    LoyaltyTransaction redeemTx = new LoyaltyTransaction();
                    redeemTx.setCustomerId(customer.getId());
                    redeemTx.setPointsChanged(-pointsUsed);
                    redeemTx.setReason("REDEEMED_FOR_DISCOUNT");
                    redeemTx.setTransactionAmount(transaction.getTotalGross());
                    loyaltyTransactionRepository.save(redeemTx);
                }
            }

            // Punkte sammeln
            int pointsEarned = (int) Math.floor(transaction.getTotalGross().doubleValue());
            if (pointsEarned > 0) {
                customer.setLoyaltyPoints(customer.getLoyaltyPoints() + pointsEarned);
                customer.setTotalSpent(customer.getTotalSpent() + transaction.getTotalGross().doubleValue());

                LoyaltyTransaction earnTx = new LoyaltyTransaction();
                earnTx.setCustomerId(customer.getId());
                earnTx.setPointsChanged(pointsEarned);
                earnTx.setReason("EARNED_FROM_PURCHASE");
                earnTx.setTransactionAmount(transaction.getTotalGross());
                loyaltyTransactionRepository.save(earnTx);
            }

            customer.setLastVisit(LocalDateTime.now());
            customerRepository.save(customer);
        }

        // 6. TSE‑Signierung (mit finalem Betrag inkl. Rabatt)
        String txId = UUID.randomUUID().toString();
        FiskalyService.FiskalyResult fiskalyResult = fiskalyService.signTransaction(txId, transaction.getTotalGross());

        transaction.setTseSignature(fiskalyResult.signature());
        transaction.setTseTransactionNumber(fiskalyResult.transactionNumber()); // ⭐ Lückenlose Nummer
        transaction.setTseTransactionId(txId);

        // 7. Transaktion speichern
        Transaction savedTransaction = transactionRepository.save(transaction);

        // 8. ⭐ Transaktion mit Items neu laden (für den Beleg)
        Transaction reloaded = transactionRepository.findByIdWithItems(savedTransaction.getId())
                .orElseThrow(() -> new RuntimeException("Transaktion mit ID " + savedTransaction.getId() + " nicht gefunden"));

        // 9. Beleg generieren
        ReceiptDto receipt = receiptPrinterService.generateReceipt(reloaded);

        log.info("✅ Transaktion {} abgeschlossen. Beleg-Nr: {}, Artikel: {}",
                reloaded.getId(),
                reloaded.getTseTransactionNumber(),
                reloaded.getItems().size());

        return receipt;
    }

    // ─── Kundenauftrag abrechnen ──────────────────────────────────────────
    @Transactional
    public ReceiptDto settleCustomerOrder(Long orderId, String paymentMethod) throws Exception {
        CustomerOrder customerOrder = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Kundenauftrag nicht gefunden"));

        if (customerOrder.getStatus() != OrderStatus.PAYMENT_REQUESTED) {
            throw new RuntimeException("Für diesen Auftrag wurde noch keine Zahlung angefordert.");
        }

        // 1. CartRequest aus Auftrag erstellen
        CartRequest cartRequest = new CartRequest();
        List<CartItemRequest> cartItems = new ArrayList<>();
        for (OrderItem item : customerOrder.getItems()) {
            CartItemRequest req = new CartItemRequest();
            req.setProductId(item.getProductId());
            req.setQuantity(item.getQuantity());
            req.setTaxType(item.getAppliedTaxType());
            cartItems.add(req);
        }
        cartRequest.setItems(cartItems);

        // 2. FinalizeRequest erstellen
        FinalizeRequest finalizeRequest = new FinalizeRequest();
        finalizeRequest.setCartRequest(cartRequest);
        finalizeRequest.setPaymentMethod(paymentMethod);
        finalizeRequest.setCustomerEmail(null); // Kein Kunde bei QR‑Bestellung
        finalizeRequest.setUseLoyaltyPoints(false);

        // 3. Transaktion durchführen (Beleg wird generiert)
        ReceiptDto receipt = this.finalizeTransaction(finalizeRequest);

        // 4. Status aktualisieren & Tisch freigeben
        customerOrder.setStatus(OrderStatus.PAID);
        customerOrderRepository.save(customerOrder);

        CafeTable table = cafeTableRepository.findById(customerOrder.getTableId())
                .orElseThrow(() -> new RuntimeException("Tisch nicht gefunden"));
        table.setOccupied(false);
        cafeTableRepository.save(table);

        log.info("✅ Kundenauftrag {} abgerechnet und Tisch {} freigegeben.", orderId, table.getTableNumber());

        return receipt;
    }
}