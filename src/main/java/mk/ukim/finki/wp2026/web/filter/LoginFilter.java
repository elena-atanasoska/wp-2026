package mk.ukim.finki.wp2026.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.annotation.WebInitParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mk.ukim.finki.wp2026.model.User;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

// Filter configured to intercept all requests except those to the ignored paths
// Multiple paths can be ignored by separating them with commas, e.g. "/login, /register, /css"
@WebFilter(filterName = "auth-filter", urlPatterns = "/*",
        dispatcherTypes = {DispatcherType.REQUEST, DispatcherType.FORWARD},
        initParams = @WebInitParam(name = "ignore-paths", value = "/, /home, /login, /register, /servlet/login, /api, /h2")
)
// Replaced by Spring Security in Exercise 8. Only active with the "servlet" profile.
@Profile("servlet")
public class LoginFilter implements Filter {
    private List<String> ignorePaths;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        Filter.super.init(filterConfig);
        // "/login, /register" -> ["/login", "/register"]
        this.ignorePaths = Arrays.stream(filterConfig.getInitParameter("ignore-paths").split(","))
                .map(String::trim)
                .toList();
    }

    // A path is ignored if it is exactly an ignored path or below it (e.g. "/css" also covers "/css/style.css")
    private boolean isIgnored(String path) {
        return this.ignorePaths.stream()
                .anyMatch(p -> path.equals(p) || path.startsWith(p + "/"));
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        // Check if the user is logged in
        HttpServletRequest req = (HttpServletRequest) servletRequest;
        HttpServletResponse resp = (HttpServletResponse) servletResponse;

        HttpSession session = req.getSession(false);
        User loggedInUser = session != null ? (User) session.getAttribute("user") : null;

        String path = req.getServletPath();

        if (loggedInUser == null && !isIgnored(path)) {
            // If the user is not logged in and the requested path is not ignored, redirect the user to the login page
            resp.sendRedirect("/login");
        } else {
            // If the user is logged in, continue with the request
            filterChain.doFilter(req, resp);
        }
    }

    @Override
    public void destroy() {
        Filter.super.destroy();
    }
}
