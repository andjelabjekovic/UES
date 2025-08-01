package swt.repository;

import swt.elasticsearch.GroupESDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupESRepository extends ElasticsearchRepository<GroupESDocument, Long> {

    List<GroupESDocument> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(String name, String description);

}
