package com.cotra.config;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.cotra.common.ApiException;
import com.cotra.common.AuthSession;
import com.cotra.common.CurrentUserId;
import com.cotra.common.ErrorCode;
import com.cotra.user.UserDao;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class CurrentUserIdArgumentResolver implements HandlerMethodArgumentResolver {
    private final UserDao userDao;

    public CurrentUserIdArgumentResolver(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUserId.class)
                && (parameter.getParameterType() == long.class
                    || parameter.getParameterType() == Long.class);
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) throws Exception {

        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }

        long userId = AuthSession.requireUserId(request);
        if (!userDao.existsActiveById(userId)) {
            AuthSession.invalidate(request);
            throw new ApiException(ErrorCode.UNAUTHENTICATED, "登录状态已失效");
        }
        return userId;
    }
}