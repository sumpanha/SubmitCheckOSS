package com.submitcheck.users;

import com.submitcheck.common.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public UserDto getProfile(UUID userId) {
        return UserDto.from(getById(userId));
    }

    @Transactional
    public UserDto updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getById(userId);
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.institution() != null) {
            user.setInstitution(request.institution().isBlank() ? null : request.institution().trim());
        }
        if (request.aiConsentEnabled() != null) {
            user.setAiConsentEnabled(request.aiConsentEnabled());
        }
        if (request.aiDetectionEnabled() != null) {
            user.setAiDetectionEnabled(request.aiDetectionEnabled());
        }
        return UserDto.from(userRepository.save(user));
    }
}
