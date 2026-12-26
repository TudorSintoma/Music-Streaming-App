package com.tudor.demo.service;

import com.tudor.demo.dto.UserUpdateDTO;
import com.tudor.demo.dto.ArtistDTO;
import com.tudor.demo.dto.ListenerDTO;
import com.tudor.demo.dto.UserDisplayDTO;
import com.tudor.demo.dto.UserCreateDTO;
import com.tudor.demo.exception.DuplicateResourceException;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.User;
import com.tudor.demo.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    private ArtistService artistService;

    private ListenerService listenerService;

    private PasswordEncoder passwordEncoder;

    public List<User> getUsers() {
        return userRepository.findAll();
    }

    public User createAccount(UserCreateDTO dto) {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new DuplicateResourceException("A user with email " + dto.getEmail() + " already exists.");
        }
        User user = new User(dto.getFullName(), dto.getEmail(), passwordEncoder.encode(dto.getPassword()));
        return userRepository.save(user);
    }

    @Transactional
    public String addAccountType(String email, String accountType) {
        return userRepository.findByEmail(email)
                .map(user -> {
                    if (user.getRole() != null) {
                        throw new IllegalArgumentException("Account type is already set");
                    }
                    if ("Artist".equalsIgnoreCase(accountType)) {
                        user.setRole("artist");
                    } else if ("Listener".equalsIgnoreCase(accountType)) {
                        user.setRole("listener");
                    } else {
                        throw new IllegalArgumentException("Invalid account type");
                    }

                    // Save user with updated role first
                    User savedUser = userRepository.save(user);

                    // Now proceed with creating Artist or Listener
                    if ("artist".equals(savedUser.getRole())) {
                        ArtistDTO artistDTO = new ArtistDTO();
                        artistDTO.setUser(savedUser);
                        artistService.addArtist(artistDTO);
                    } else if ("listener".equals(savedUser.getRole())) {
                        ListenerDTO listenerDTO = new ListenerDTO();
                        listenerDTO.setUser(savedUser);
                        listenerService.addListener(listenerDTO);
                    }

                    return accountType + " added successfully";
                })
                .orElseThrow(() -> new RuntimeException("User not found"));
    }


    public Optional<User> login(String email, String password) {
        return userRepository.findByEmail(email)
                .filter(user -> password != null && passwordEncoder.matches(password, user.getPassword()));
    }

    public Optional<User> getProfile(String name) {
        return userRepository.findByFullName(name);
    }

    public User updateUser(Integer id, UserUpdateDTO dto) {
        User existing = getUserById(id);
        existing.setFullName(dto.getFullName());
        return userRepository.save(existing);
    }

    public void deleteUser(Integer id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User with id " + id + " not found");
        }
        userRepository.deleteById(id);
    }

    public User getUserById(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with id " + id + " not found"));
    }

    public List<UserDisplayDTO> getUserSummariesByIds(List<Integer> userIds) {
        return userRepository.findAllById(userIds).stream()
                .map(this::convertToUserDisplayDTO)
                .collect(Collectors.toList());
    }

    private UserDisplayDTO convertToUserDisplayDTO(User user) {
        return Optional.of(new UserDisplayDTO())
                .map(dto -> {
                    dto.setUserId(user.getUserId());
                    dto.setFullName(user.getFullName());
                    dto.setImagePath(user.getImagePath());
                    return dto;
                }).orElseThrow();
    }

    public Optional<String> getUserRoleById(Integer userId) {
        return userRepository.findById(userId)
                .map(User::getRole)
                .map(Optional::ofNullable)
                .orElse(Optional.empty());
    }
}
