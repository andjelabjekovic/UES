package swt.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import swt.elasticsearch.PostESDocument;

import java.util.List;

public interface PostESRepository extends ElasticsearchRepository<PostESDocument, Long> {
    List<PostESDocument> findByTitleContainingIgnoreCaseOrTextContainingIgnoreCaseOrPdfContentContainingIgnoreCase(
            String title, String text, String pdf);
}
