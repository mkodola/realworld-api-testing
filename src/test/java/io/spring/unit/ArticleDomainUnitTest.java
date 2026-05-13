package io.spring.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.spring.core.article.Article;
import io.spring.core.article.Tag;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArticleDomainUnitTest {

  @Test
  void should_update_title_and_regenerate_slug_but_leave_body_unchanged() {
    Article article =
        new Article("Original Title", "original desc", "original body", Arrays.asList("java"), "u1");
    String originalBody = article.getBody();

    article.update("Completely Different Title", "", "");

    assertEquals("completely-different-title", article.getSlug());
    assertEquals("Completely Different Title", article.getTitle());
    assertEquals(originalBody, article.getBody()); // body must stay
    assertEquals("original desc", article.getDescription()); // desc must stay
  }

  @Test
  void should_deduplicate_tags_keeping_only_unique_names() {
    Article article =
        new Article("Title", "desc", "body", Arrays.asList("java", "java", "spring", "spring", "testing"), "u1");

    List<Tag> tags = article.getTags();
    long javaCount = tags.stream().filter(t -> t.getName().equals("java")).count();
    long springCount = tags.stream().filter(t -> t.getName().equals("spring")).count();

    assertEquals(1L, javaCount);
    assertEquals(1L, springCount);
    assertEquals(3, tags.size()); // java, spring, testing
  }
}
