package io.spring.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import io.spring.application.article.ArticleCommandService;
import io.spring.application.article.NewArticleParam;
import io.spring.application.article.UpdateArticleParam;
import io.spring.core.article.Article;
import io.spring.core.article.ArticleRepository;
import io.spring.core.user.User;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ArticleCommandServiceUnitTest {

  @Mock private ArticleRepository articleRepository;
  @InjectMocks private ArticleCommandService articleCommandService;

  private User user;

  @BeforeEach
  void setUp() {
    user = new User("author@test.com", "author", "password", "bio", "image");
  }

  @Test
  void should_assign_creator_id_when_creating_article() {
    NewArticleParam param =
        NewArticleParam.builder()
            .title("Spring Boot Testing")
            .description("Guide to testing")
            .body("Detailed content about testing strategies")
            .tagList(Arrays.asList("java", "testing"))
            .build();

    Article created = articleCommandService.createArticle(param, user);

    assertEquals(user.getId(), created.getUserId());
    assertEquals("spring-boot-testing", created.getSlug());
    verify(articleRepository).save(created);
  }

  @Test
  void should_update_slug_when_title_changes() {
    Article article =
        new Article("Old Title", "desc", "body", Arrays.asList("tag"), user.getId());
    String originalSlug = article.getSlug();
    UpdateArticleParam updateParam = new UpdateArticleParam("Completely New Title", "", "");

    articleCommandService.updateArticle(article, updateParam);

    assertEquals("completely-new-title", article.getSlug());
    assert !article.getSlug().equals(originalSlug);
    verify(articleRepository).save(article);
  }
}
