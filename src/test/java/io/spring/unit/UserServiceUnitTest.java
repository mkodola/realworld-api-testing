package io.spring.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.spring.application.user.RegisterParam;
import io.spring.application.user.UpdateUserCommand;
import io.spring.application.user.UpdateUserParam;
import io.spring.application.user.UserService;
import io.spring.core.user.User;
import io.spring.core.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceUnitTest {

  @Mock private UserRepository userRepository;
  @Mock private PasswordEncoder passwordEncoder;

  private UserService userService;

  @BeforeEach
  void setUp() {
    userService =
        new UserService(userRepository, "https://default.image/avatar.jpg", passwordEncoder);
  }

  @Test
  void should_store_encoded_password_not_raw_when_creating_user() {
    RegisterParam param = new RegisterParam("user@test.com", "testuser", "plainPassword");
    when(passwordEncoder.encode("plainPassword")).thenReturn("$2a$10$hashedValue");

    User created = userService.createUser(param);

    verify(passwordEncoder).encode("plainPassword");
    assertEquals("$2a$10$hashedValue", created.getPassword());
    assert !created.getPassword().equals("plainPassword");
  }

  @Test
  void should_apply_partial_update_and_persist_changed_fields() {
    User user = new User("old@test.com", "oldname", "pass", "old bio", "old-image");
    UpdateUserParam updateParam =
        UpdateUserParam.builder().email("new@test.com").username("newname").bio("new bio").build();
    UpdateUserCommand command = new UpdateUserCommand(user, updateParam);

    userService.updateUser(command);

    assertEquals("new@test.com", user.getEmail());
    assertEquals("newname", user.getUsername());
    assertEquals("new bio", user.getBio());
    assertEquals("old-image", user.getImage()); // unchanged field stays
    verify(userRepository).save(user);
  }
}
