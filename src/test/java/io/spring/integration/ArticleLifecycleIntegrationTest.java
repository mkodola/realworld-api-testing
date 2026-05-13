package io.spring.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.spring.application.ArticleQueryService;
import io.spring.application.data.ArticleData;
import io.spring.core.article.Article;
import io.spring.core.article.ArticleRepository;
import io.spring.core.user.User;
import io.spring.core.user.UserRepository;
import io.spring.infrastructure.repository.MyBatisArticleFavoriteRepository;
import io.spring.infrastructure.repository.MyBatisArticleRepository;
import io.spring.infrastructure.repository.MyBatisUserRepository;
import java.util.Arrays;
import java.util.Optional;
import org.joda.time.DateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = Replace.NONE)
@MybatisTest
@Import({
  ArticleQueryService.class,
  MyBatisArticleRepository.class,
  MyBatisUserRepository.class,
  MyBatisArticleFavoriteRepository.class
})
class ArticleLifecycleIntegrationTest {

  @Autowired private ArticleQueryService articleQueryService;
  @Autowired private ArticleRepository articleRepository;
  @Autowired private UserRepository userRepository;

  private User user;

  @BeforeEach
  void setUp() {
    user = new User("lifecycle@test.com", "lifecycle", "pass", "bio", "img");
    userRepository.save(user);
  }

  @Test
  void should_persist_article_and_retrieve_by_slug() {
    Article article =
        new Article(
            "Lifecycle Article",
            "Article description",
            "Article body",
            Arrays.asList("java", "spring"),
            user.getId(),
            new DateTime());
    articleRepository.save(article);

    Optional<ArticleData> result = articleQueryService.findBySlug(article.getSlug(), user);

    assertTrue(result.isPresent());
    assertEquals(article.getSlug(), result.get().getSlug());
    assertEquals(article.getTitle(), result.get().getTitle());
    assertTrue(result.get().getTagList().contains("java"));
  }

  @Test
  void should_update_article_and_reflect_new_slug() {
    Article article =
        new Article("Original Title", "desc", "body", Arrays.asList("tag"), user.getId(), new DateTime());
    articleRepository.save(article);

    article.update("Updated Title", "", "");
    articleRepository.save(article);

    assertTrue(articleQueryService.findBySlug("updated-title", user).isPresent());
    assertFalse(articleQueryService.findBySlug("original-title", user).isPresent());
  }

  @Test
  void should_remove_article_and_no_longer_be_findable() {
    Article article =
        new Article("Temp Article", "desc", "body", Arrays.asList("tag"), user.getId(), new DateTime());
    articleRepository.save(article);
    assertTrue(articleQueryService.findBySlug(article.getSlug(), user).isPresent());

    articleRepository.remove(article);

    assertFalse(articleQueryService.findBySlug(article.getSlug(), user).isPresent());
  }
}
