package com.example.demo.repository;

import com.example.demo.model.TssEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TssRepository extends JpaRepository<TssEntity, String> {

}
