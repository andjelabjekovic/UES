package swt.controller;
import org.springframework.http.HttpStatus;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import swt.dto.CommentDTO;
import swt.dto.PostDTO;
import swt.dto.PostSearchResultDTO;
import swt.dto.ReactionDTO;
import swt.service.CommentService;
import swt.service.PostService;
import swt.util.ApiDataResponse;
import swt.util.ApiResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;


import swt.elasticsearch.PostESDocument;


import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import java.security.Principal;
import java.time.LocalDateTime;

import static org.springframework.http.HttpStatus.OK;

@RestController
@RequiredArgsConstructor
@RequestMapping("/post")
public class PostController {
    @Autowired
    private final PostService service;
    private final CommentService commentService;
   

    // ===============================
    // Endpoint za pretragu objava
    // ===============================
    @GetMapping("/search")
    public List<PostSearchResultDTO> searchPosts(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String text,
            @RequestParam(required = false) String pdf,
            @RequestParam(required = false) Integer minLikes,
            @RequestParam(required = false) Integer maxLikes,
            @RequestParam(defaultValue = "OR") String operator
    ) {
        return service.searchPosts(title, text, pdf, minLikes, maxLikes, operator);
    }

    @GetMapping("/user")
    public ResponseEntity<ApiDataResponse> getUserPosts(Principal authUser) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                        true,
                        "Successfully retrieved data",
                        LocalDateTime.now(),
                        service.getUserPosts(authUser)
                ),
                OK
        );
    }

    @GetMapping
    public ResponseEntity<ApiDataResponse> getPosts(Principal authUser) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                        true,
                        "Successfully retrieved data",
                        LocalDateTime.now(),
                        service.getPosts(authUser)
                ),
                OK
        );
    }

  /*  @PostMapping("/create")
    public ResponseEntity<ApiResponse> createPost(
            @RequestBody PostDTO postDTO,
            Principal authUser
    ) {

       return new ResponseEntity<>(
               new ApiResponse(
                       true,
                       service.createPost(postDTO.getContent(), authUser),
                       LocalDateTime.now()
               ),
               OK
       );
    }*/
   @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<ApiResponse> createPost(
        @RequestParam("content") String content,
        @RequestParam("pdf") MultipartFile pdf,
        Principal authUser
) {
    return new ResponseEntity<>(
            new ApiResponse(
                    true,
                    service.createPost(content, pdf, authUser),
                    LocalDateTime.now()
            ),
            HttpStatus.OK
    );
}


    @PatchMapping("/{postId}")
    public ResponseEntity<ApiResponse> editPost(
            @RequestBody PostDTO postDTO,
            Principal authUser,
            @PathVariable Long postId) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.editPost(postId, postDTO.getContent(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<ApiResponse> deletePost(
            Principal authUser,
            @PathVariable Long postId) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.deletePost(postId, authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @PutMapping("/{postId}/react")
    public ResponseEntity<ApiResponse> addReactionToPost(
            Principal authUser,
            @PathVariable Long postId,
            @RequestBody ReactionDTO reactionDTO
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.addReactionToPost(postId, reactionDTO.getReaction(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @PostMapping("/{postId}/comment")
    public ResponseEntity<ApiResponse> addCommentToPost(
            Principal authUser,
            @PathVariable Long postId,
            @RequestBody CommentDTO commentDTO
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        commentService.addCommentToPost(postId, commentDTO.getText(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }
        @GetMapping("/search/simple")
        public ResponseEntity<?> searchPosts(@RequestParam("query") String query) {
        List<PostESDocument> results = service.searchPosts(query);
        return ResponseEntity.ok(results);
        }

}
