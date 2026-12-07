package com.fashionshop.dao.impl;

import com.fashionshop.dao.AdminActivityDAO;
import com.fashionshop.model.AdminActivity;
import com.fashionshop.util.DBConnection;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AdminActivityDAOImpl implements AdminActivityDAO {
    private final DBConnection dbConnection;

    public AdminActivityDAOImpl(DBConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public List<AdminActivity> findRecent(String keyword, String action, int limit) {
        List<AdminActivity> logs = new ArrayList<>();
        String sql = "SELECT * FROM admin_activity_logs WHERE (actor_username LIKE ? OR target_username LIKE ? OR reason LIKE ?) "
                + "AND (? = '' OR action = ?) ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection conn = dbConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, action == null ? "" : action);
            ps.setString(5, action == null ? "" : action);
            ps.setInt(6, Math.max(1, Math.min(limit, 200)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AdminActivity log = new AdminActivity();
                    log.setId(rs.getLong("id"));
                    log.setActorUsername(rs.getString("actor_username"));
                    log.setTargetUsername(rs.getString("target_username"));
                    log.setAction(rs.getString("action"));
                    log.setBeforeValue(rs.getString("before_value"));
                    log.setAfterValue(rs.getString("after_value"));
                    log.setReason(rs.getString("reason"));
                    log.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    logs.add(log);
                }
            }
        } catch (SQLException e) {
            // Không hiển thị nhật ký trống như thể thành công khi thiếu migration hoặc DB lỗi.
            throw new IllegalStateException("Không thể đọc nhật ký quản trị. Kiểm tra database và migration upgrade_admin_accounts.sql.", e);
        }
        return logs;
    }
}
