
package com.farmshare.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.farmshare.dto.RegisterRequest;
import com.farmshare.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    public void testRegisterUserSuccess() {
    	RegisterRequest request = new RegisterRequest();

    	request.setName("Rahul Patil");
    	request.setEmail("rahul@gmail.com");
    	request.setPassword("Rahul@123");
    	request.setPhone("9876543210");
    }
}
