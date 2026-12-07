package com.fashionshop;

import com.fashionshop.dao.impl.AdminActivityDAOImpl;
import com.fashionshop.dao.impl.UserDAOImpl;
import com.fashionshop.model.AdminActivity;
import com.fashionshop.model.User;
import com.fashionshop.service.impl.UserServiceImpl;
import com.fashionshop.util.DBConnection;
import com.fashionshop.util.SessionAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.sql.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Không ghi vào database thật. Kiểm tra transaction tài khoản + nhật ký bằng JDBC trên H2. */
class AdminAccountJdbcTest {
    private String url;
    private UserDAOImpl users;
    private UserServiceImpl service;
    private AdminActivityDAOImpl activities;

    @BeforeEach
    void setUp() throws Exception {
        url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000";
        DBConnection db = mock(DBConnection.class);
        when(db.getConnection()).thenAnswer(invocation -> DriverManager.getConnection(url));
        users = new UserDAOImpl(db);
        service = new UserServiceImpl(users);
        activities = new AdminActivityDAOImpl(db);
        execute("CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) UNIQUE, password VARCHAR(255), full_name VARCHAR(100), email VARCHAR(100), phone VARCHAR(20), address TEXT, role VARCHAR(20), locked BOOLEAN NOT NULL DEFAULT FALSE, session_version BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        execute("CREATE TABLE admin_activity_logs (id BIGINT AUTO_INCREMENT PRIMARY KEY, actor_id BIGINT NOT NULL, actor_username VARCHAR(50) NOT NULL, target_id BIGINT NOT NULL, target_username VARCHAR(50) NOT NULL, action VARCHAR(30) NOT NULL, before_value VARCHAR(30) NOT NULL, after_value VARCHAR(30) NOT NULL, reason VARCHAR(500) NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        execute("INSERT INTO users (id, username, password, full_name, role) VALUES (1, 'admin', 'secret-admin', 'Admin', 'ADMIN'), (2, 'seller', 'secret-seller', 'Người bán', 'SELLER'), (3, 'customer', 'secret-customer', 'Khách hàng', 'USER'), (4, 'otheradmin', 'secret-other', 'Admin khác', 'ADMIN')");
        execute("CREATE TABLE retained_orders (id BIGINT PRIMARY KEY)");
        execute("INSERT INTO retained_orders VALUES (7)");
    }

    @Test
    void lockingBlocksLoginAndUnlockingNeverRevivesOldSessions() throws Exception {
        User original = service.login("seller", "secret-seller");
        assertNotNull(original);
        MockHttpSession oldSession = new MockHttpSession();
        oldSession.setAttribute("sessionVersion", original.getSessionVersion());
        assertTrue(SessionAccess.isValid(oldSession, original));
        assertTrue(service.setLocked(1L, 2L, true, "Tạm ngừng quyền truy cập"));
        assertNull(service.login("seller", "secret-seller"));
        assertFalse(SessionAccess.isValid(oldSession, users.findById(2L)));
        assertTrue(service.setLocked(1L, 2L, false, "Đã xác minh tài khoản"));
        User unlocked = service.login("seller", "secret-seller");
        assertNotNull(unlocked);
        assertEquals(2, unlocked.getSessionVersion());
        assertFalse(SessionAccess.isValid(oldSession, unlocked));
        MockHttpSession fresh = new MockHttpSession();
        fresh.setAttribute("sessionVersion", unlocked.getSessionVersion());
        assertTrue(SessionAccess.isValid(fresh, unlocked));
        assertEquals(1, scalar("SELECT COUNT(*) FROM retained_orders"));
    }

    @Test
    void roleChangeStoresActorTargetBeforeAfterReasonAndRevokesSessions() {
        assertTrue(service.updateRole(1L, 3L, "SELLER", "  Cấp quyền vận hành  "));
        assertEquals("SELLER", users.findById(3L).getRole());
        assertEquals(1, users.findById(3L).getSessionVersion());
        List<AdminActivity> logs = activities.findRecent("customer", "CHANGE_ROLE", 20);
        assertEquals(1, logs.size());
        AdminActivity log = logs.get(0);
        assertEquals("admin", log.getActorUsername());
        assertEquals("customer", log.getTargetUsername());
        assertEquals("USER", log.getBeforeValue());
        assertEquals("SELLER", log.getAfterValue());
        assertEquals("Cấp quyền vận hành", log.getReason());
        assertNotNull(log.getCreatedAt());
        assertTrue(service.updateRole(1L, 3L, "USER", "Thu hồi quyền vận hành"));
        assertEquals(2, users.findById(3L).getSessionVersion());
        assertEquals("USER", users.findById(3L).getRole());
    }

    @Test
    void adminAccountsSelfChangesAndNonAdminActorsAreProtected() {
        assertFalse(service.setLocked(1L, 1L, true, "Khóa chính mình"));
        assertFalse(service.setLocked(1L, 4L, true, "Khóa Admin khác"));
        assertFalse(service.updateRole(1L, 4L, "USER", "Thu hồi quyền Admin"));
        assertFalse(service.updateRole(1L, 3L, "ADMIN", "Cấp quyền Admin"));
        assertFalse(service.updateRole(2L, 3L, "SELLER", "Không đủ quyền"));
        assertFalse(users.updateAccess(2L, 3L, null, true, "Gọi thẳng DAO"));
        assertFalse(users.updateAccess(1L, 4L, null, true, "Gọi thẳng DAO"));
        assertFalse(users.updateAccess(1L, 3L, "ADMIN", null, "Gọi thẳng DAO"));
        assertEquals("ADMIN", users.findById(4L).getRole());
        assertFalse(users.findById(4L).isLocked());
        assertTrue(activities.findRecent("", "", 200).isEmpty());
    }

    @Test
    void reasonIsRequiredNoOpsDoNotCreateAuditNoiseAndLockedAccountsStayLockedOnRoleChange() {
        assertFalse(service.setLocked(1L, 2L, true, "  "));
        assertFalse(service.updateRole(1L, 3L, "SELLER", "x"));
        assertFalse(service.setLocked(1L, 2L, true, "x".repeat(501)));
        assertFalse(service.updateRole(1L, 2L, "SELLER", "Quyền không đổi"));
        assertFalse(service.setLocked(1L, 2L, false, "Trạng thái không đổi"));
        assertTrue(activities.findRecent("", "", 200).isEmpty());
        assertTrue(service.setLocked(1L, 3L, true, "Khóa để xác minh"));
        assertTrue(service.updateRole(1L, 3L, "SELLER", "Cấp quyền sau xem xét"));
        assertTrue(users.findById(3L).isLocked());
        assertNull(service.login("customer", "secret-customer"));
    }

    @Test
    void accountMutationRollsBackWhenAuditWriteFails() throws Exception {
        execute("ALTER TABLE admin_activity_logs ADD CONSTRAINT reject_lock CHECK (action <> 'LOCK_ACCOUNT')");
        assertFalse(service.setLocked(1L, 2L, true, "Kiểm tra rollback"));
        assertFalse(users.findById(2L).isLocked());
        assertEquals(0, users.findById(2L).getSessionVersion());
        assertTrue(activities.findRecent("", "", 200).isEmpty());
    }

    @Test
    void simultaneousLockRequestsProduceOneChangeAndOneAuditEntry() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Boolean> lock = () -> { start.await(); return service.setLocked(1L, 2L, true, "Khóa đồng thời"); };
            Future<Boolean> first = pool.submit(lock);
            Future<Boolean> second = pool.submit(lock);
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, users.findById(2L).getSessionVersion());
            assertEquals(1, activities.findRecent("", "", 200).size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void auditFiltersAreBoundedAndParameterised() {
        assertTrue(service.setLocked(1L, 2L, true, "Kiểm tra nhân sự"));
        assertTrue(service.setLocked(1L, 2L, false, "Đã xử lý"));
        assertTrue(service.updateRole(1L, 3L, "SELLER", "Nhân sự mới"));
        assertEquals(1, activities.findRecent("", "", 1).size());
        assertEquals(1, activities.findRecent("seller", "LOCK_ACCOUNT", 200).size());
        assertEquals(3, activities.findRecent("admin", "", 200).size());
        assertTrue(activities.findRecent("' OR 1=1 --", "", 200).isEmpty());
        assertTrue(activities.findRecent("secret-seller", "", 200).isEmpty());
    }

    private void execute(String sql) throws SQLException {
        try (Connection conn = DriverManager.getConnection(url); Statement stmt = conn.createStatement()) { stmt.execute(sql); }
    }

    private int scalar(String sql) throws SQLException {
        try (Connection conn = DriverManager.getConnection(url); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }
}
