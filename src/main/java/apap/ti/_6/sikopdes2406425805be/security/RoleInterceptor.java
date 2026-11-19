package apap.ti._6.sikopdes2406425805be.security;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import apap.ti._6.sikopdes2406425805be.exceptions.ForbiddenException;
import apap.ti._6.sikopdes2406425805be.exceptions.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RoleInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RoleInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }

        AuthUser user = (AuthUser) request.getAttribute(AuthUser.REQUEST_ATTRIBUTE);
        if (user == null) {
            throw new UnauthorizedException();
        }

        RequireRole rule = method.getMethodAnnotation(RequireRole.class);
        if (rule == null) {
            rule = method.getBeanType().getAnnotation(RequireRole.class);
        }
        if (rule == null) {
            log.warn("Endpoint {} tidak punya @RequireRole, akses ditolak", method.getShortLogMessage());
            throw new ForbiddenException();
        }

        if (!Arrays.asList(rule.value()).contains(user.role())) {
            throw new ForbiddenException();
        }
        return true;
    }
}