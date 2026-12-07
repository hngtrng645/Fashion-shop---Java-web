package com.fashionshop.service;

import com.fashionshop.model.User;
import java.util.List;

public interface UserService {
    User login(String username, String password);
    User findByUsername(String username);
    User findById(Long id);
    List<User> getAllUsers();
    boolean register(User user);
    boolean updateProfile(User user);
    boolean updateRole(Long actorId, Long id, String role, String reason);
    boolean setLocked(Long actorId, Long id, boolean locked, String reason);
    boolean changePassword(Long userId, String oldPassword, String newPassword);
}
