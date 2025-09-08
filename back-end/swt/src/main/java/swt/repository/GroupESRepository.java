package swt.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import swt.elasticsearch.GroupESDocument;

@Repository
public interface GroupESRepository extends ElasticsearchRepository<GroupESDocument, Long> {

    List<GroupESDocument> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrPdfContentContainingIgnoreCase(
        String name, String description, String pdf
    );
}
