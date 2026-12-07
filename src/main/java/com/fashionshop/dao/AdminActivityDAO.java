package com.fashionshop.dao;

import com.fashionshop.model.AdminActivity;
import java.util.List;

public interface AdminActivityDAO {
    List<AdminActivity> findRecent(String keyword, String action, int limit);
}
