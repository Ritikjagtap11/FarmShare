package com.farmshare.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.farmshare.dto.EquipmentRequestDTO;
import com.farmshare.dto.EquipmentResponseDTO;
import com.farmshare.entities.Equipment;
import com.farmshare.exception.EquipmentNotFoundException;
import com.farmshare.repository.BookingRepository;
import com.farmshare.repository.EquipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;

    private final BookingRepository bookingRepository;
    
    private final CloudinaryImageService cloudinaryImageService;

    // 1. Add Equipment
    @Override
    public EquipmentResponseDTO addEquipment(EquipmentRequestDTO dto) {

        Equipment equipment = new Equipment();

        mapToEntity(dto, equipment);

        String imageUrl = cloudinaryImageService.uploadImage(dto.getImage());
        equipment.setImageUrl(imageUrl);

        Equipment savedEquipment = equipmentRepository.save(equipment);

        return mapToDTO(savedEquipment);
    }

    // 2. Get All Equipment
    @Override
    @Transactional(readOnly = true)
    public List<EquipmentResponseDTO> getAllEquipment() {

        return equipmentRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    // 3. Get Equipment By ID
    @Override
    @Transactional(readOnly = true)
    public EquipmentResponseDTO getEquipmentById(Long id) {

        Equipment equipment = findEquipmentById(id);

        return mapToDTO(equipment);
    }

    // 4. Update Equipment
    @Override
    public EquipmentResponseDTO updateEquipment(Long id, EquipmentRequestDTO dto) {

        Equipment equipment = findEquipmentById(id);

        mapToEntity(dto, equipment);

        // Replace image only when admin selects a new one
        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            String imageUrl = cloudinaryImageService.uploadImage(dto.getImage());
            equipment.setImageUrl(imageUrl);
        }

        Equipment updatedEquipment = equipmentRepository.save(equipment);

        return mapToDTO(updatedEquipment);
    }

    // 5. Delete Equipment
    @Override
    public String deleteEquipment(Long id) {

        Equipment equipment = findEquipmentById(id);

        // Check Booking History
        if (!bookingRepository
                .findByEquipment_Id(id).isEmpty()) {

            throw new IllegalStateException(
                "Cannot delete equipment because booking history exists.");
        }

        equipmentRepository.delete(equipment);

        return "Equipment deleted successfully";
    }

    // Helper Method - Find Equipment By ID
    private Equipment findEquipmentById(Long id) {

        return equipmentRepository.findById(id)
                .orElseThrow(() ->
                    new EquipmentNotFoundException(
                        "Equipment not found with ID " + id));
    }

    // RequestDTO to Entity
    private void mapToEntity(
            EquipmentRequestDTO dto,
            Equipment equipment) {

        equipment.setName(dto.getName());
        equipment.setCategory(dto.getCategory());
        equipment.setDescription(dto.getDescription());
        equipment.setPricePerDay(dto.getPricePerDay());
        equipment.setLocation(dto.getLocation());
        equipment.setAvailable(dto.getAvailable());
    }

    // Entity to ResponseDTO
    private EquipmentResponseDTO mapToDTO(Equipment equipment) {

        return new EquipmentResponseDTO(
                equipment.getId(),
                equipment.getName(),
                equipment.getCategory(),
                equipment.getDescription(),
                equipment.getPricePerDay(),
                equipment.getLocation(),
                equipment.getAvailable(),
                equipment.getImageUrl()
        );
    }
}