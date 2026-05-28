package io.github.jpfast.cloud.common.filter;

import io.github.jpfast.cloud.common.context.UserContext;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserContextFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        try {
            String userIdHeader = httpRequest.getHeader("X-User-Id");
            if (userIdHeader != null && !userIdHeader.isEmpty()) {
                UserContext.setUserId(Long.parseLong(userIdHeader));
            }
            String userNameHeader = httpRequest.getHeader("X-User-Name");
            if (userNameHeader != null && !userNameHeader.isEmpty()) {
                UserContext.setUserName(userNameHeader);
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }
}
