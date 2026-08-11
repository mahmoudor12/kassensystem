package com.example.demo.repository;


import com.example.demo.model.CafeTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CafeTableRepository extends JpaRepository<CafeTable, Long> {
}