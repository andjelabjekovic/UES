package swt.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import swt.model.Group;

import java.util.Optional;

@Transactional
public interface GroupRepository extends JpaRepository<Group, Long> {

    Optional<Group> findByIdAndIsSuspendedIs(Long id, Boolean suspended);
    @org.springframework.data.jpa.repository.Query("""
SELECT new swt.dto.GroupDataDTO(g.id, g.name, g.description, g.pdfUrl)
FROM Group g
""")
java.util.List<swt.dto.GroupDataDTO> findAllAsDto();

}
