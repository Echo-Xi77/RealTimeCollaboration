package com.example.collab.security;

import com.example.collab.common.BizException;
import com.example.collab.mapper.PermissionMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private final PermissionMapper permissionMapper;

    public PermissionInterceptor(PermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequirePerm permission = handlerMethod.getMethodAnnotation(RequirePerm.class);
        if (permission == null) {
            permission = handlerMethod.getBeanType().getAnnotation(RequirePerm.class);
        }
        if (permission == null) {
            return true;
        }

        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (!permissionMapper.hasPermission(userId, permission.value())) {
            throw new BizException(403, "无权限");
        }
        return true;
    }
}
