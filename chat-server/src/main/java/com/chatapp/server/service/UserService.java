package com.chatapp.server.service;

import com.chatapp.server.entity.UserEntity;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Insert if absent — userId and userName are the same value. */
    @Transactional
    public UserEntity upsert(String userId) {
        return userRepository.findById(userId)
                .orElseGet(() -> userRepository.save(new UserEntity(userId)));
    }

    public boolean exists(String userId) {
        return userRepository.existsById(userId);
    }
}
