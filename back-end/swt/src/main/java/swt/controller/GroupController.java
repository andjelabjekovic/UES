package swt.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import swt.dto.RequestProcessDTO;
import swt.dto.PostDTO;
import swt.dto.SuspendGroupDTO;
import swt.service.GroupService;
import swt.util.ApiDataResponse;
import swt.util.ApiResponse;
import org.springframework.http.MediaType;

import java.security.Principal;
import java.time.LocalDateTime;

import org.springframework.web.multipart.MultipartFile;//pdf
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequiredArgsConstructor
@RequestMapping("/group")
public class GroupController {

    private final GroupService service;

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse> createGroup(
            @RequestParam("name") String name,    
            @RequestParam("description") String description,
            @RequestParam("pdf") MultipartFile pdf,
            Principal authUser
    ){

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.createGroup(name,description,pdf, authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<ApiDataResponse> getGroupInfo(
            @PathVariable Long groupId,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                    true,
                    "Successfully retrieved data",
                    LocalDateTime.now(),
                    service.getGroupInfo(groupId, authUser)
                ),
                OK
        );
    }

    @PatchMapping("/{groupId}/suspend")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse> suspendGroup(
            @PathVariable Long groupId,
            Principal authUser,
            @RequestBody SuspendGroupDTO suspendGroupDTO
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.suspendGroup(groupId, suspendGroupDTO.getSuspendedReason(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @PostMapping("/{groupId}/create-post")
    public ResponseEntity<ApiResponse> createPost(
            @PathVariable Long groupId,
            @RequestBody PostDTO postDTO,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.createPost(groupId, postDTO.getContent(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @PostMapping("/{groupId}/create-request")
    public ResponseEntity<ApiResponse> createRequest(
            @PathVariable Long groupId,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.createRequest(groupId, authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @GetMapping("/{groupId}/posts")
    public ResponseEntity<ApiDataResponse> getPosts(
            @PathVariable Long groupId,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                        true,
                        "Successfully retrieved data",
                        LocalDateTime.now(),
                        service.getPosts(groupId, authUser)
                ),
                OK
        );
    }

    @GetMapping("/{groupId}/requests")
    public ResponseEntity<ApiDataResponse> getGroupRequests(
            @PathVariable Long groupId,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                        true,
                        "Successfully retrieved data",
                        LocalDateTime.now(),
                        service.getGroupRequests(groupId, authUser)
                ),
                OK
        );
    }

    @PatchMapping("/{groupId}/requests/{requestId}")
    public ResponseEntity<ApiResponse> processGroupRequest(
            @PathVariable Long groupId,
            @PathVariable Long requestId,
            @RequestBody RequestProcessDTO dto,
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiResponse(
                        true,
                        service.processGroupRequest(groupId, requestId, dto.getApproved(), authUser),
                        LocalDateTime.now()
                ),
                OK
        );
    }

    @GetMapping()
    public ResponseEntity<ApiDataResponse> getAllGroups(
            Principal authUser
    ) {

        return new ResponseEntity<>(
                new ApiDataResponse(
                        true,
                        "Successfully retrieved data",
                        LocalDateTime.now(),
                        service.getAllGroups(authUser)
                )
                ,
                OK
        );
    }
        @GetMapping("/search")
public ResponseEntity<ApiDataResponse> searchGroups(
        @RequestParam(required = false) String query,          // global quick search (opciono, zbog unazad kompatibilnosti)
        @RequestParam(required = false) String qName,          // pretraga po nazivu
        @RequestParam(required = false) String qDescription,   // pretraga po opisu
        @RequestParam(required = false) String qPdf,           // pretraga po tekstu iz PDF-a
        @RequestParam(required = false, defaultValue = "OR") String operator, // AND ili OR
        @RequestParam(required = false) Integer minPosts,      // opseg: donja
        @RequestParam(required = false) Integer maxPosts       // opseg: gornja
) {
    return new ResponseEntity<>(
            new ApiDataResponse(
                    true,
                    "Successfully searched",
                    LocalDateTime.now(),
                    service.searchGroupsAdvanced(query, qName, qDescription, qPdf, operator, minPosts, maxPosts)
            ),
            OK
    );
}


        
}
