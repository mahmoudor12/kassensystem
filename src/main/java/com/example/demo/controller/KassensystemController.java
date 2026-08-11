package com.example.demo.controller;

import com.example.demo.dto.*;
import com.example.demo.model.*;

import com.example.demo.repository.ProductRepository;
import com.example.demo.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:3000") // السماح لـ Next.js
public class KassensystemController {

    private final ProductRepository productRepository;
    private final TransactionService transactionService;

    //Frontend
    @GetMapping("/products")
    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    //
    @PostMapping("/transactions/calculate")
    public CartResponse calculateCart(@RequestBody CartRequest request) {
        return transactionService.calculateCart(request);
    }

    //
    @PostMapping("/transactions/finalize")
    public Transaction finalizeTransaction(@RequestBody FinalizeRequest request) throws Exception {
        return transactionService.finalizeTransaction(request);
    }
}