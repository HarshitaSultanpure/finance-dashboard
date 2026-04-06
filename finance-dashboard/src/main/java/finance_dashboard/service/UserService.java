package finance_dashboard.service;

import finance_dashboard.dto.request.CreateUserRequest;
import finance_dashboard.dto.request.UpdateUserRequest;
import finance_dashboard.dto.response.UserResponse;
import finance_dashboard.enums.UserStatus;
import finance_dashboard.exception.AccessDeniedException;
import finance_dashboard.exception.DuplicateResourceException;
import finance_dashboard.exception.InvalidOperationException;
import finance_dashboard.exception.ResourceNotFoundException;
import finance_dashboard.model.User;
import finance_dashboard.repository.UserRepository;
import finance_dashboard.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can create new users"
            );
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "User", "email", request.getEmail()
            );
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(UserStatus.ACTIVE)
                .build();

        User savedUser = userRepository.save(user);

        log.info("User created: {} | Role: {} | By: {}",
                savedUser.getEmail(),
                savedUser.getRole(),
                UserContext.getCurrentUser().getEmail());

        return mapToResponse(savedUser);

    }

    @Transactional(readOnly = true)

    public List<UserResponse> getAllUsers() {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can view all users"
            );
        }

        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can view user details"
            );
        }

        User user = findUserById(id);
        return mapToResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getMyProfile() {
        User currentUser = UserContext.getCurrentUser();
        return mapToResponse(currentUser);
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can update user details"
            );
        }

        User user = findUserById(id);

        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName());
        }

        if (request.getRole() != null) {
            if (!request.getRole().equals(user.getRole())) {
                validateAdminCount(user);
            }
            user.setRole(request.getRole());
        }

        if (request.getStatus() != null) {
            if (UserStatus.INACTIVE.equals(request.getStatus())) {
                if (user.getId().equals(UserContext.getCurrentUser().getId())) {
                    throw new InvalidOperationException(
                            "You cannot deactivate your own account"
                    );
                }
                validateAdminCount(user);
            }
            user.setStatus(request.getStatus());
        }

        User updatedUser = userRepository.save(user);

        log.info("User updated: {} | By: {}",
                updatedUser.getEmail(),
                UserContext.getCurrentUser().getEmail());

        return mapToResponse(updatedUser);
    }

    @Transactional
    public void deactivateUser(Long id) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can deactivate users"
            );
        }

        if (id.equals(UserContext.getCurrentUser().getId())) {
            throw new InvalidOperationException(
                    "You cannot deactivate your own account"
            );
        }
        User user = findUserById(id);

        if (UserStatus.INACTIVE.equals(user.getStatus())) {
            throw new InvalidOperationException(
                    "User is already inactive"
            );
        }
        validateAdminCount(user);

        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);

        log.info("User deactivated: {} | By: {}",
                user.getEmail(),
                UserContext.getCurrentUser().getEmail());
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "id", id
                ));
    }

    private void validateAdminCount(User userBeingModified) {
        if (userBeingModified.getRole()
                .equals(finance_dashboard.enums.Role.ADMIN)) {

            long activeAdminCount = userRepository
                    .findByRoleAndStatus(
                            finance_dashboard.enums.Role.ADMIN,
                            UserStatus.ACTIVE
                    )
                    .size();

            if (activeAdminCount <= 1) {
                throw new InvalidOperationException(
                        "Cannot perform this action. " +
                                "At least one active ADMIN must exist in the system."
                );
            }
        }
    }

    public UserResponse mapToResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
