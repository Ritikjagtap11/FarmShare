package com.farmshare.service;

import java.util.List;

import com.farmshare.dto.EquipmentRequestDTO;
import com.farmshare.dto.EquipmentResponseDTO;

public interface EquipmentService {

    // 1. Add New Equipment
    EquipmentResponseDTO addEquipment(
            EquipmentRequestDTO equipmentDTO);

    // 2. Get All Equipment
    List<EquipmentResponseDTO> getAllEquipment();

    // 3. Get Equipment By ID
    EquipmentResponseDTO getEquipmentById(Long id);

    // 4. Update Equipment
    EquipmentResponseDTO updateEquipment(
            Long id, EquipmentRequestDTO equipmentDTO);

    // 5. Delete Equipment
    String deleteEquipment(Long id);

}