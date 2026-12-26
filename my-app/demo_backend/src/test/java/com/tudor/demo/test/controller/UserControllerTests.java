package com.tudor.demo.test.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tudor.demo.controller.UserController;
import com.tudor.demo.dto.UserCreateDTO;
import com.tudor.demo.dto.UserUpdateDTO;
import com.tudor.demo.model.User;
import com.tudor.demo.service.UserService;
import com.tudor.demo.utils.CurrentUser;
import com.tudor.demo.utils.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class UserControllerTests {

    private MockMvc mockMvc;

    @Mock
    private UserService userService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private UserController userController;

    private User testUser;
    private UserCreateDTO userCreateDTO;

    @BeforeEach
    public void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();
        testUser = new User("John Doe", "john.doe@example.com", "password123!");
        testUser.setUserId(1);
        userCreateDTO = new UserCreateDTO();
        userCreateDTO.setFullName("John Doe");
        userCreateDTO.setEmail("john.doe@example.com");
        userCreateDTO.setPassword("password123!");
    }

    @Test
    public void testGetUsers() throws Exception {
        when(userService.getUsers()).thenReturn(List.of(testUser));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$[0].fullName").value(testUser.getFullName()))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    public void testGetUserById() throws Exception {
        when(userService.getUserById(1)).thenReturn(testUser);

        mockMvc.perform(get("/users/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$.fullName").value(testUser.getFullName()))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    public void testCreateAccount() throws Exception {
        when(userService.createAccount(any(UserCreateDTO.class))).thenReturn(testUser);
        when(jwtUtil.createToken("john.doe@example.com", "pending")).thenReturn("jwt");

        mockMvc.perform(post("/create-account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(userCreateDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$.email").value(testUser.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.token").value("jwt"));
    }

    @Test
    public void testUpdateUser() throws Exception {
        when(userService.updateUser(eq(1), any(UserUpdateDTO.class))).thenReturn(testUser);

        mockMvc.perform(put("/users/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(testUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$.fullName").value(testUser.getFullName()))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    public void testDeleteUser() throws Exception {

        doNothing().when(userService).deleteUser(1);


        mockMvc.perform(delete("/users/{id}", 1))
                .andExpect(status().isOk());
        verify(userService, times(1)).deleteUser(1);
    }

    @Test
    public void testGetUserByFullName() throws Exception {

        when(userService.getProfile("John Doe")).thenReturn(Optional.of(testUser));

        mockMvc.perform(get("/users/fullName/{fullName}", "John Doe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$.fullName").value(testUser.getFullName()))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    public void testAddAccountType() throws Exception {
        when(currentUser.get()).thenReturn(testUser);
        when(userService.addAccountType("john.doe@example.com", "Listener")).thenReturn("Listener added successfully");
        when(jwtUtil.createToken(any(), any())).thenReturn("jwt");

        mockMvc.perform(post("/add-account-type")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(Map.of("accountType", "Listener"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Listener added successfully"))
                .andExpect(jsonPath("$.token").value("jwt"));
    }

    @Test
    public void testLogin() throws Exception {
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "john.doe@example.com");
        loginRequest.put("password", "password");

        when(userService.login("john.doe@example.com", "password")).thenReturn(Optional.of(testUser));

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getUserId()))
                .andExpect(jsonPath("$.fullName").value(testUser.getFullName()))
                .andExpect(jsonPath("$.email").value(testUser.getEmail()));
    }
}