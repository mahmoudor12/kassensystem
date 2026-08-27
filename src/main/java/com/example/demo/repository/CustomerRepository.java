package com.example.demo.repository;

import com.example.demo.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // 1. Suche nach Kunden (wie vorhin besprochen)
    @Query("SELECT c FROM Customer c WHERE c.firstName LIKE %:query% OR c.lastName LIKE %:query% OR c.email LIKE %:query%")
    List<Customer> searchCustomers(@Param("query") String query);

    // 2. Gesamtzahl aller Kunden ermitteln
    @Query("SELECT COUNT(c) FROM Customer c")
    long countTotalCustomers();

    // 3. Summe aller Treuepunkte von allen Kunden berechnen
    @Query("SELECT SUM(c.loyaltyPoints) FROM Customer c")
    Long sumTotalPoints();

    // 4. Den Kunden mit den meisten Punkten finden
    @Query("SELECT c FROM Customer c ORDER BY c.loyaltyPoints DESC LIMIT 1")
    Customer findTopCustomerByPoints();

    // Methode zum Finden per E-Mail (Spring Data leitet das automatisch fehlerfrei her,
    // weil 'email' ein echtes Feld in Customer ist)
    java.util.Optional<Customer> findByEmail(String email);
}