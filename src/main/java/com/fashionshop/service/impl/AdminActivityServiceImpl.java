package com.fashionshop.service.impl;

import com.fashionshop.dao.AdminActivityDAO;
import com.fashionshop.model.AdminActivity;
import com.fashionshop.service.AdminActivityService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminActivityServiceImpl implements AdminActivityService {
    private final AdminActivityDAO activityDAO;

    public AdminActivityServiceImpl(AdminActivityDAO activityDAO) {
        this.activityDAO = activityDAO;
    }

    @Override
    public List<AdminActivity> getRecentActivities(String keyword, String action, int limit) {
        return activityDAO.findRecent(keyword, action, limit);
    }
}
