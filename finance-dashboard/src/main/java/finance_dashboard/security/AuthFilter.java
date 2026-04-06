package finance_dashboard.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import finance_dashboard.dto.response.ApiResponse;
import finance_dashboard.enums.UserStatus;
import finance_dashboard.model.User;
import finance_dashboard.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthFilter extends OncePerRequestFilter{
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public static final String USER_ID_HEADER = "X-User-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String userIdHeader = request.getHeader(USER_ID_HEADER);
        if (userIdHeader == null || userIdHeader.isBlank()) {
            log.warn("Request rejected — missing {} header: {}",
                    USER_ID_HEADER, request.getRequestURI());
            sendErrorResponse(response,
                    HttpStatus.UNAUTHORIZED,
                    "Missing " + USER_ID_HEADER + " header. " +
                            "All requests must include a valid user ID.");
            return;
        }
        Long userId;
        try {
            userId = Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException e) {
            log.warn("Request rejected — invalid user ID format: {}",
                    userIdHeader);
            sendErrorResponse(response,
                    HttpStatus.BAD_REQUEST,
                    "Invalid " + USER_ID_HEADER + " value. Must be a numeric user ID.");
            return;
        }

        Optional<User> userOpt = userRepository.findById(userId);

        if (userOpt.isEmpty()) {
            log.warn("Request rejected — user not found with id: {}", userId);
            sendErrorResponse(response,
                    HttpStatus.UNAUTHORIZED,
                    "User not found with id: " + userId);
            return;
        }

        User user = userOpt.get();
        if (UserStatus.INACTIVE.equals(user.getStatus())) {
            log.warn("Request rejected — inactive user attempted access: {}",
                    user.getEmail());
            sendErrorResponse(response,
                    HttpStatus.FORBIDDEN,
                    "Your account has been deactivated. " +
                            "Please contact an administrator.");
            return;
        }

        UserContext.setCurrentUser(user);
        log.debug("Authenticated user: {} | Role: {} | URI: {}",
                user.getEmail(), user.getRole(), request.getRequestURI());

        try {
            filterChain.doFilter(request, response);
        } finally {
            UserContext.clear();
            log.debug("UserContext cleared for thread: {}",
                    Thread.currentThread().getName());
        }
    }

        private void sendErrorResponse(HttpServletResponse response,
                HttpStatus status,
                String message) throws IOException {
            response.setStatus(status.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            ApiResponse<Void> errorResponse = ApiResponse.error(message);

            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            mapper.disable(com.fasterxml.jackson.databind.SerializationFeature
                    .WRITE_DATES_AS_TIMESTAMPS);

            response.getWriter().write(
                    mapper.writeValueAsString(errorResponse)
            );
        }
}
