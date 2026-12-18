package com.cotra.auth;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public final class SessionManager {
    public static final String USER_ID = "userId";

    private SessionManager() {
    }

    public static void establish(HttpServletRequest request, long userId) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(USER_ID, userId);
    }
    
    public static void invalidate(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public static long requireUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(USER_ID) instanceof Long userId)) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }
}
