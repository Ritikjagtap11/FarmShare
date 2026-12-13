package com.farmshare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.farmshare.entities.Equipment;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    List<Equipment> findByAvailableTrue();

    List<Equipment> findByNameContainingIgnoreCase(String name);

    List<Equipment> findByCategoryIgnoreCaseAndAvailableTrue(String category);
}