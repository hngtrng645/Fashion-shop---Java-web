package com.fashionshop.service.impl;

import com.fashionshop.dao.UserDAO;
import com.fashionshop.model.User;
import com.fashionshop.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserDAO userDAO;

    public UserServiceImpl(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public User login(String username, String password) {
        User user = userDAO.findByUsername(username);
        if (user != null && !user.isLocked() && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }

    @Override
    public User findByUsername(String username) {
        return userDAO.findByUsername(username);
    }

    @Override
    public User findById(Long id) {
        return userDAO.findById(id);
    }

    @Override
    public List<User> getAllUsers() {
        return userDAO.findAll();
    }

    @Override
    public boolean register(User user) {
        if (userDAO.findByUsername(user.getUsername()) != null) {
            return false; // username đã tồn tại
        }
        user.setRole("USER");
        return userDAO.insert(user);
    }

    @Override
    public boolean updateProfile(User user) {
        return userDAO.update(user);
    }

    @Override
    public boolean updateRole(Long actorId, Long id, String role, String reason) {
        if (!"USER".equals(role) && !"SELLER".equals(role)) return false;
        return canManage(actorId, id, reason) && userDAO.updateAccess(actorId, id, role, null, reason.trim());
    }

    @Override
    public boolean setLocked(Long actorId, Long id, boolean locked, String reason) {
        return canManage(actorId, id, reason) && userDAO.updateAccess(actorId, id, null, locked, reason.trim());
    }

    private boolean canManage(Long actorId, Long id, String reason) {
        if (actorId == null || id == null || actorId.equals(id) || reason == null
                || reason.trim().length() < 3 || reason.trim().length() > 500) return false;
        User actor = userDAO.findById(actorId);
        User target = userDAO.findById(id);
        return actor != null && "ADMIN".equals(actor.getRole()) && !actor.isLocked()
                && target != null && ("USER".equals(target.getRole()) || "SELLER".equals(target.getRole()));
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userDAO.findById(userId);
        if (user != null && user.getPassword().equals(oldPassword)) {
            return userDAO.updatePassword(userId, newPassword);
        }
        return false;
    }
}
