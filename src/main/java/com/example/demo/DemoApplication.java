package com.example.demo;
import com.example.demo.model.*;
import com.example.demo.repository.*;
import com.example.demo.service.FiskalyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.Arrays;

@Slf4j
@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
	}

	// Initialisierung der TSS/TSE beim Start der Anwendung (optional)
	@Bean
	public CommandLineRunner initFiskaly(FiskalyService fiskalyService) {
		return args -> {
			try {
				// initializeTss() prüft die DB, authentifiziert sich selbst und
				// erstellt nur dann eine neue TSS, wenn noch keine existiert.
				fiskalyService.initializeTss();
			} catch (Exception e) {
				log.error("❌ Fiskaly Initialisierung fehlgeschlagen: {}", e.getMessage());
			}
		};
	}
	@Bean
	public CommandLineRunner initDatabase(ProductRepository productRepository) {
		return args -> {
			if (productRepository.count() == 0) {
				log.info("🚀 Seeding initial products...");

				Product cappuccino = new Product(null, "Cappuccino", 2.80, "Kaffee", "coffee.png", TaxType.FOR_HERE);
				Product latte = new Product(null, "Latte Macchiato", 3.20, "Kaffee", "coffee.png", TaxType.FOR_HERE);
				Product espresso = new Product(null, "Espresso", 2.00, "Kaffee", "coffee.png", TaxType.FOR_HERE);
				Product iceVanilla = new Product(null, "Vanille-Eis", 1.50, "Ice Café", "ice.png", TaxType.TAKE_AWAY);
				Product iceChocolate = new Product(null, "Schoko-Eis", 1.70, "Ice Café", "ice.png", TaxType.TAKE_AWAY);
				Product cheeseCake = new Product(null, "Käsekuchen", 3.50, "Gebäck", "cake.png", TaxType.FOR_HERE);
				Product croissant = new Product(null, "Croissant", 2.20, "Gebäck", "bread.png", TaxType.TAKE_AWAY);
				Product brownie = new Product(null, "Schoko-Brownie", 2.90, "Gebäck", "cake.png", TaxType.FOR_HERE);

				productRepository.saveAll(Arrays.asList(
						cappuccino, latte, espresso,
						iceVanilla, iceChocolate,
						cheeseCake, croissant, brownie
				));

				log.info("✅ 8 Products seeded successfully!");
			} else {
				log.info("ℹ️ Database already contains products. Skipping seeder.");
			}
		};
	}
}