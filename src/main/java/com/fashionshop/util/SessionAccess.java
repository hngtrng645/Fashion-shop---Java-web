package com.fashionshop.util;

import com.fashionshop.model.User;
import jakarta.servlet.http.HttpSession;

public final class SessionAccess {
    private SessionAccess() {}

    public static boolean isValid(HttpSession session, User user) {
        if (user == null || user.isLocked()) return false;
        Object version = session.getAttribute("sessionVersion");
        long loginVersion = version instanceof Number number ? number.longValue() : 0;
        return loginVersion == user.getSessionVersion();
    }
}
