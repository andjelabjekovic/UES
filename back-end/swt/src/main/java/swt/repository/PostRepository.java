package swt.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import swt.model.Post;
import swt.model.User;
// DODAJ OVO:
import org.springframework.data.repository.query.Param;

import java.util.List;

@Transactional
public interface PostRepository extends JpaRepository<Post, Long> {

    List<Post> findAllByUser(User user);
    @Query("SELECT p FROM Post p WHERE p NOT IN (SELECT gp.posts FROM Group gp WHERE gp.posts IS NOT EMPTY)")
    List<Post> findPosts();
    
@Query("select count(p) from Group gp left join gp.posts p where gp.id = :groupId")
long countPostsInGroup(@Param("groupId") Long groupId);

@Query("""
    select coalesce(avg(size(p.reactions)), 0)
    from Group gp
    left join gp.posts p
    where gp.id = :groupId
""")
double avgReactionsInGroup(@Param("groupId") Long groupId);
@Query("""
    select count(r)
    from Group gp
    join gp.posts p
    join p.reactions r
    where gp.id = :groupId and r.type = :type
""")
long countReactionsInGroupByType(@Param("groupId") Long groupId,
                                 @Param("type") swt.enums.ReactionType type);


}
