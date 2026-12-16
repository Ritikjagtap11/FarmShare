package com.farmshare.service;


import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.farmshare.dto.RegisterRequest;
import com.farmshare.entities.User;
import com.farmshare.enums.UserRole;
import com.farmshare.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {
	
	private final UserRepository userRepository;
	
	private final PasswordEncoder passEncoder;
	
	public void registerUser(RegisterRequest request) {
		if(userRepository.existsByEmail(request.getEmail())) {
			throw new IllegalArgumentException("Email already registered");
		}
		
		User user = new User();
		user.setName(request.getName());
		user.setEmail(request.getEmail());
		user.setPhone(request.getPhone());
		
		String encodedPassword = passEncoder.encode(request.getPassword());
		user.setPassword(encodedPassword);
		
		user.setRole(UserRole.USER);
		
		userRepository.save(user);
	}
	
	public List<User> getAllUsers() {
	    return userRepository.findAll();
	}
}


