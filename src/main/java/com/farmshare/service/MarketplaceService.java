package com.farmshare.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.farmshare.entities.Equipment;
import com.farmshare.repository.EquipmentRepository;

@Service
public class MarketplaceService {
	
	private final EquipmentRepository equipmentRepository;
	
	public MarketplaceService(EquipmentRepository equipmentRepository) {
		this.equipmentRepository = equipmentRepository;
	}
	
	// calls method,fetch equipmnat avil=T,
	public List<Equipment> getAvailableEquipment(){
		return equipmentRepository.findByAvailableTrue();
	}
	
	//finds name similar(% %) stream->processes returned list
	//keeps only available equipment
	//collects the filtered results
	public List<Equipment> searchEquipment(String name){
		return equipmentRepository.findByNameContainingIgnoreCase(name)
				.stream()
				.filter(equipment -> Boolean.TRUE.equals(equipment.getAvailable()))
				.toList();
	}
	
	
	public List<Equipment> getEquipmentByCategory(String category){
		
		return equipmentRepository
				.findByCategoryIgnoreCaseAndAvailableTrue(category);
	}
	
	public Equipment getEquipmentById(Long id) {
		
		return equipmentRepository.findById(id)
				.orElseThrow(()->
				new IllegalArgumentException("Equipment not found with ID: " + id));
	}

}





