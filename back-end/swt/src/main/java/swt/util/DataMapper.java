package swt.util;

import swt.dto.*;
import swt.model.Group;
import swt.model.GroupRequest;
import swt.model.Post;
import swt.model.Comment;

import java.util.Comparator;
import java.util.List;

public class DataMapper {

    public static List<PostDataDTO> getPostDTOs(List<Post> posts) {
        return posts.stream()
                .sorted(Comparator.comparing(Post::getCreationTime).reversed())
                .map(post -> new PostDataDTO(
                        post.getId(),
                        post.getContent(),
                        post.getCreationTime(),
                        new UserDataDTO(
                                post.getUser().getId(),
                                post.getUser().getUsername(),
                                post.getUser().getDisplayName()
                        ),
                        post.getComments().stream()
                                .filter(comment -> comment.getParent() == null)
                                .map(DataMapper::mapComment)
                                .toList(),
                        post.getReactions().stream()
                                .map(reaction -> new ReactionDataDTO(
                                        reaction.getId(),
                                        new UserDataDTO(
                                                reaction.getUser().getId(),
                                                reaction.getUser().getUsername(),
                                                reaction.getUser().getDisplayName()
                                        ),
                                        reaction.getType(),
                                        reaction.getTimestamp()
                                )).toList(),
                        post.getPdfUrl()
                )).toList();
    }

    private static CommentDataDTO mapComment(Comment comment) {
        return new CommentDataDTO(
                comment.getId(),
                new UserDataDTO(
                        comment.getUser().getId(),
                        comment.getUser().getUsername(),
                        comment.getUser().getDisplayName()
                ),
                comment.getText(),
                comment.getTimestamp(),
                comment.getReactions().stream()
                        .map(reaction -> new ReactionDataDTO(
                                reaction.getId(),
                                new UserDataDTO(
                                        reaction.getUser().getId(),
                                        reaction.getUser().getUsername(),
                                        reaction.getUser().getDisplayName()
                                ),
                                reaction.getType(),
                                reaction.getTimestamp()
                        )).toList(),
                comment.getReplies() != null
                        ? comment.getReplies().stream().map(DataMapper::mapComment).toList()
                        : List.of()
        );
    }

    public static List<GroupRequestDataDTO> getGroupRequestDTOs(List<GroupRequest> requests) {
        return requests.stream()
                .sorted(Comparator.comparing(GroupRequest::getCreatedAt).reversed())
                .map(groupRequest -> new GroupRequestDataDTO(
                        groupRequest.getId(),
                        groupRequest.getCreatedAt(),
                        new UserDataDTO(
                                groupRequest.getUser().getId(),
                                groupRequest.getUser().getUsername(),
                                groupRequest.getUser().getDisplayName()
                        )
                )).toList();
    }

    public static GroupInfoDataDTO mapGroupToGroupInfoDTO(Group group) {
        return new GroupInfoDataDTO(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getCreationDate(),
                group.getUsers().size(),
                group.getPosts().size(),
                false
        );
    }
}
