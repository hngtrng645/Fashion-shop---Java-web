package com.fashionshop.service;

import com.fashionshop.model.AdminActivity;
import java.util.List;

public interface AdminActivityService {
    List<AdminActivity> getRecentActivities(String keyword, String action, int limit);
}
