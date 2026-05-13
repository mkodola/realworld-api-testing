package io.spring.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.spring.application.ArticleQueryService;
import io.spring.application.data.ArticleData;
import io.spring.core.article.Article;
import io.spring.core.article.ArticleRepository;
import io.spring.core.favorite.ArticleFavorite;
import io.spring.core.favorite.ArticleFavoriteRepository;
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
class ArticleFavoriteIntegrationTest {

  @Autowired private ArticleRepository articleRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private ArticleFavoriteRepository articleFavoriteRepository;
  @Autowired private ArticleQueryService articleQueryService;

  private User author;
  private User reader;
  private Article article;

  @BeforeEach
  void setUp() {
    author = new User("author@fav.com", "favauthor", "pass", "", "");
    reader = new User("reader@fav.com", "favreader", "pass", "", "");
    userRepository.save(author);
    userRepository.save(reader);
    article =
        new Article("Favorite Test Article", "desc", "body", Arrays.asList("tag"), author.getId(), new DateTime());
    articleRepository.save(article);
  }

  @Test
  void should_increment_favorite_count_and_mark_favorited_after_favoriting() {
    articleFavoriteRepository.save(new ArticleFavorite(article.getId(), reader.getId()));

    Optional<ArticleData> result = articleQueryService.findBySlug(article.getSlug(), reader);

    assertTrue(result.isPresent());
    assertEquals(1, result.get().getFavoritesCount());
    assertTrue(result.get().isFavorited());
  }

  @Test
  void should_decrement_count_and_mark_unfavorited_after_removing_favorite() {
    ArticleFavorite favorite = new ArticleFavorite(article.getId(), reader.getId());
    articleFavoriteRepository.save(favorite);
    articleFavoriteRepository.remove(favorite);

    Optional<ArticleData> result = articleQueryService.findBySlug(article.getSlug(), reader);

    assertTrue(result.isPresent());
    assertEquals(0, result.get().getFavoritesCount());
    assertFalse(result.get().isFavorited());
  }
}
