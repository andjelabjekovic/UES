package swt.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import swt.elasticsearch.GroupESDocument;

@Repository
public interface GroupESRepository extends ElasticsearchRepository<GroupESDocument, Long> {

    // već postoji:
    List<GroupESDocument> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrPdfContentContainingIgnoreCase(
        String name, String description, String pdf
    );

    // NOVO: pojedinačne metode po polju (koristimo ih da napravimo uniju kandidata)
    List<GroupESDocument> findByNameContainingIgnoreCase(String name);
    List<GroupESDocument> findByDescriptionContainingIgnoreCase(String description);
    List<GroupESDocument> findByPdfContentContainingIgnoreCase(String pdf);
}
