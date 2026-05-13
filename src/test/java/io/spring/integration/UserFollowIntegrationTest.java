package io.spring.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.spring.application.ArticleQueryService;
import io.spring.application.Page;
import io.spring.application.ProfileQueryService;
import io.spring.application.data.ArticleDataList;
import io.spring.application.data.ProfileData;
import io.spring.core.article.Article;
import io.spring.core.article.ArticleRepository;
import io.spring.core.user.FollowRelation;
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
  ProfileQueryService.class,
  ArticleQueryService.class,
  MyBatisUserRepository.class,
  MyBatisArticleRepository.class,
  MyBatisArticleFavoriteRepository.class
})
class UserFollowIntegrationTest {

  @Autowired private UserRepository userRepository;
  @Autowired private ProfileQueryService profileQueryService;
  @Autowired private ArticleQueryService articleQueryService;
  @Autowired private ArticleRepository articleRepository;

  private User reader;
  private User writer;

  @BeforeEach
  void setUp() {
    reader = new User("reader@test.com", "reader", "pass", "reader bio", "img");
    writer = new User("writer@test.com", "writer", "pass", "writer bio", "img");
    userRepository.save(reader);
    userRepository.save(writer);
  }

  @Test
  void should_find_profile_with_following_false_when_not_following() {
    Optional<ProfileData> profile = profileQueryService.findByUsername(writer.getUsername(), reader);

    assertTrue(profile.isPresent());
    assertEquals(writer.getUsername(), profile.get().getUsername());
    assertFalse(profile.get().isFollowing());
  }

  @Test
  void should_show_following_true_after_following_user() {
    userRepository.saveRelation(new FollowRelation(reader.getId(), writer.getId()));

    Optional<ProfileData> profile = profileQueryService.findByUsername(writer.getUsername(), reader);

    assertTrue(profile.isPresent());
    assertTrue(profile.get().isFollowing());
  }

  @Test
  void should_see_followed_author_articles_in_feed() {
    Article article =
        new Article("Writer Feed Article", "desc", "body", Arrays.asList("test"), writer.getId(), new DateTime());
    articleRepository.save(article);
    userRepository.saveRelation(new FollowRelation(reader.getId(), writer.getId()));

    ArticleDataList feed = articleQueryService.findUserFeed(reader, new Page());

    assertEquals(1, feed.getCount());
    assertEquals(article.getSlug(), feed.getArticleDatas().get(0).getSlug());
    assertTrue(feed.getArticleDatas().get(0).getProfileData().isFollowing());
  }
}
