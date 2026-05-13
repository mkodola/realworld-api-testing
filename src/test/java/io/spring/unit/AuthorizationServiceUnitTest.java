package io.spring.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.spring.core.article.Article;
import io.spring.core.service.AuthorizationService;
import io.spring.core.user.User;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class AuthorizationServiceUnitTest {

  @Test
  void should_allow_article_author_to_write_article() {
    User author = new User("author@test.com", "author", "pass", "", "");
    Article article = new Article("Title", "desc", "body", Arrays.asList("tag"), author.getId());

    assertTrue(AuthorizationService.canWriteArticle(author, article));
  }

  @Test
  void should_deny_different_user_from_writing_article_they_do_not_own() {
    User author = new User("author@test.com", "author", "pass", "", "");
    User stranger = new User("stranger@test.com", "stranger", "pass", "", "");
    Article article = new Article("Title", "desc", "body", Arrays.asList("tag"), author.getId());

    assertFalse(AuthorizationService.canWriteArticle(stranger, article));
  }
}
