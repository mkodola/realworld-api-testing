package io.spring.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import io.spring.application.user.DuplicatedEmailValidator;
import io.spring.core.user.User;
import io.spring.core.user.UserRepository;
import java.util.Optional;
import javax.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EmailValidatorUnitTest {

  @Mock private UserRepository userRepository;
  @Mock private ConstraintValidatorContext context;

  private DuplicatedEmailValidator validator;

  @BeforeEach
  void setUp() {
    validator = new DuplicatedEmailValidator();
    ReflectionTestUtils.setField(validator, "userRepository", userRepository);
  }

  @Test
  void should_reject_email_already_registered_in_database() {
    User existing = new User("taken@test.com", "someone", "pass", "", "");
    when(userRepository.findByEmail("taken@test.com")).thenReturn(Optional.of(existing));

    assertFalse(validator.isValid("taken@test.com", context));
  }

  @Test
  void should_accept_email_not_present_in_database() {
    when(userRepository.findByEmail("fresh@test.com")).thenReturn(Optional.empty());

    assertTrue(validator.isValid("fresh@test.com", context));
  }
}
