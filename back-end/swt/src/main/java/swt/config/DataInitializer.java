package swt.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import swt.enums.Role;
import swt.model.User;
import swt.repository.UserRepository;

@Component
@RequiredArgsConstructor
public class DataInitializer {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    public void initAdminUser() {
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .email("admin@example.com")
                    .firstName("System")
                    .lastName("Administrator")
                    .role(Role.ADMIN)
                    .build();

            userRepository.save(admin);
            System.out.println(" Predefinisani admin korisnik je uspešno kreiran.");
        }
    }
}
