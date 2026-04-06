package finance_dashboard.dto.request;

import finance_dashboard.enums.Role;
import finance_dashboard.enums.UserStatus;
import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateUserRequest {
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;
    private Role role;
    private UserStatus status;
}
