package swt.service;

import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import swt.dto.*;
import swt.exception.*; // ili tvoj paket gde je MinioService
import swt.model.*;
import swt.repository.GroupRepository;
import swt.repository.PostRepository;
import swt.util.DataMapper;
import swt.elasticsearch.GroupESDocument;
import org.springframework.beans.factory.annotation.Autowired;
import swt.repository.GroupESRepository;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupService {

    @Autowired
    private GroupESRepository groupESRepository;
     private final PostRepository postRepository;
    private final GroupRepository repository;
    private final MinioService minioService; // koristiš constructor injection (preporuka)
    


    private static final Logger LOGGER = LogManager.getLogger(CommentService.class);

public String createGroup(String name, String description, MultipartFile pdf, Principal authUser) {

    if (name == null || name.isBlank()) {
        throw new FieldBlankException("Group name");
    }
    if (description == null || description.isBlank()) {
        throw new FieldBlankException("Group description");
    }
    if (pdf == null || pdf.isEmpty()) {
        throw new FieldBlankException("PDF document is required");
    }

    var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

    // 1) Upload PDF u MinIO
    String pdfUrl = minioService.upload(pdf, "groups");

    // 2) Parsiranje teksta iz PDF-a (lokalni helper ispod metode)
    String pdfText = extractPdfText(pdf);

    // 3) Kreiranje grupe
    var group = Group.builder()
            .name(name)
            .description(description)
            .pdfUrl(pdfUrl)
            .creationDate(LocalDateTime.now())
            .isSuspended(false)
            .groupAdmins(new ArrayList<>())
            .users(new ArrayList<>())
            .posts(new ArrayList<>())
            .build();

    var groupAdmin = new GroupAdmin(user, group);
    group.getGroupAdmins().add(groupAdmin);
    group.getUsers().add(GroupRequest.builder()
            .createdAt(LocalDateTime.now())
            .approved(true)
            .at(LocalDateTime.now())
            .user(user)
            .group(group)
            .build()
    );

    try {
        var savedGroup = repository.save(group);
        LOGGER.info("User {} created group with id {}", user.getUsername(), savedGroup.getId());

        // 4) Indeksiranje u Elasticsearch
        GroupESDocument esDoc = GroupESDocument.builder()
                .id(savedGroup.getId())
                .name(savedGroup.getName())
                .description(savedGroup.getDescription())
                .pdfContent(pdfText) // dodaj polje u dokument ako već ne postoji
                .build();

        groupESRepository.save(esDoc);

        return "Group created successfully";
    } catch (Exception e) {
        LOGGER.error("Error creating group", e);
        throw new GroupCreationException();
    }
}

// Helper metoda SAMO za createGroup
private String extractPdfText(MultipartFile pdf) {
    try (var inputStream = pdf.getInputStream();
         var document = org.apache.pdfbox.pdmodel.PDDocument.load(inputStream)) {

        org.apache.pdfbox.text.PDFTextStripper stripper = new org.apache.pdfbox.text.PDFTextStripper();
        return stripper.getText(document);

    } catch (Exception e) {
        throw new RuntimeException("Failed to extract text from PDF", e);
    }
}



    public GroupInfoDataDTO getGroupInfo(Long groupId, Principal authUser) {

        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));
        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        LOGGER.info("User {} requested info for group with id {}", user.getUsername(), groupId);
        var groupDTO = DataMapper.mapGroupToGroupInfoDTO(group);
        groupDTO.setIsUserInGroup(isUserInGroup(group, user));
        return groupDTO;
    }

    public String suspendGroup(Long groupId, String suspendedReason, Principal authUser) {

        if (suspendedReason == null || suspendedReason.isBlank()) {
            throw new SuspendedReasonNeededException();
        }

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();
        var group = repository.findById(groupId).orElseThrow(() -> new ItemNotFoundException("Group"));

        if (group.getIsSuspended()) {
            throw new GroupAlreadySuspendedException();
        }

        group.setIsSuspended(true);
        group.setSuspendedReason(suspendedReason);
        group.getGroupAdmins().clear();
        repository.save(group);


        LOGGER.info("System admin {} suspended group with id {}", user.getUsername(), groupId);
        return "Group suspended successfully";
    }

    public String createPost(Long groupId, String postContent, Principal authUser) {

        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));

        if (postContent.isBlank()) {
            throw new FieldBlankException("Post content");
        }

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        if (!isUserInGroup(group, user)) {
            LOGGER.warn("User {} is not a member of the group with id {}", user.getUsername(), groupId);
            throw new UserNotInGroupException();
        }

        var post = Post.builder()
                .content(postContent)
                .creationTime(LocalDateTime.now())
                .user(user)
                .build();

        group.getPosts().add(post);

        repository.save(group);

        LOGGER.info("User {} created post in group with id {}", user.getUsername(), group.getId());
        return "Post created successfully";
    }

    private static boolean isUserInGroup(Group group, User user) {
        return group.getUsers()
                .stream()
                .anyMatch(groupUser -> groupUser.getUser().getUsername().equals(user.getUsername())
                        && Boolean.TRUE.equals(groupUser.getApproved()));
    }


    public String createRequest(Long groupId, Principal authUser) {

        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));
        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        var existingGroupRequest = group.getUsers()
                .stream()
                .filter(groupReq -> groupReq.getUser().getUsername().equals(user.getUsername()))
                .findFirst()
                .orElse(null);

        if (existingGroupRequest != null) {
            if (existingGroupRequest.getApproved() == null)
                throw new RequestAlreadyExistsException("pending");
            if (existingGroupRequest.getApproved())
                throw new RequestAlreadyExistsException("accepted");
            else
                throw new RequestAlreadyExistsException("rejected");
        }

        var groupRequest = GroupRequest.builder()
                .group(group)
                .createdAt(LocalDateTime.now())
                .user(user)
                .group(group)
                .build();

        group.getUsers().add(groupRequest);

        repository.save(group);

        LOGGER.info("User {} created request to join group with id {}", user.getUsername(), group.getId());
        return "Request sent";
    }

    public List<PostDataDTO> getPosts(Long groupId, Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();
        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));

        if (!isUserInGroup(group, user)) {
            LOGGER.warn("User {} is not a member of the group with id {}", user.getUsername(), groupId);
            throw new UserNotInGroupException();
        }

        LOGGER.info("User {} requested posts from group with id {}", user.getUsername(), groupId);
        return DataMapper.getPostDTOs(group.getPosts());
    }


    public List<GroupRequestDataDTO> getGroupRequests(Long groupId, Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();
        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));

        if (!isUserAdministrator(user, group)) {
            LOGGER.warn("User {} is not an administrator of the group with id {}", user.getUsername(), groupId);
            throw new UserNotGroupAdministratorException();
        }

        var requests = group.getUsers()
                .stream()
                .filter(groupRequest -> groupRequest.getApproved() == null)
                .toList();

        LOGGER.info("Administrator {} requested group requests for group with id {}", user.getUsername(), groupId);
        return DataMapper.getGroupRequestDTOs(requests);
    }

    public String processGroupRequest(Long groupId, Long requestId, Boolean approved, Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();
        var group = repository.findByIdAndIsSuspendedIs(groupId, false).orElseThrow(() -> new ItemNotFoundException("Group"));

        if (!isUserAdministrator(user, group)) {
            LOGGER.warn("User {} is not an administrator of the group with id {}", user.getUsername(), groupId);
            throw new UserNotGroupAdministratorException();
        }

        var request = group.getUsers()
                .stream()
                .filter(groupRequest -> Objects.equals(groupRequest.getId(), requestId))
                .findFirst().orElseThrow(() -> new ItemNotFoundException("Group request"));

        if (request.getApproved() != null) {
            throw new GroupRequestAlreadyProcessedException();
        }

        request.setApproved(approved);
        repository.save(group);

        if (approved) {
            LOGGER.info("Administrator {} approved request with id {} for group with id {}", user.getUsername(), requestId, group.getId());
            return "Request approved";
        }
        LOGGER.info("Administrator {} rejected request with id {} for group with id {}", user.getUsername(), requestId, group.getId());
        return "Request rejected";
    }

    private static boolean isUserAdministrator(User user, Group group) {
        return group.getGroupAdmins()
                .stream()
                .anyMatch(groupAdmin -> groupAdmin.getUser().getUsername().equals(user.getUsername()));
    }

    public List<GroupsDataDTO> getAllGroups(Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        return repository.findAll()
                .stream()
                .filter(group -> !group.getIsSuspended())
                .map(group -> new GroupsDataDTO(
                        group.getId(),
                        group.getName(),
                        group.getDescription(),
                        group.getPdfUrl(),
                        checkIfUserIsMember(group, user)
                )
        ).toList();
    }

    private boolean checkIfUserIsMember(Group group, User user) {
        return group.getUsers().stream().anyMatch(groupUser -> groupUser.getUser().getUsername().equals(user.getUsername()));
    }

public List<GroupSearchResultDTO> searchGroupsAdvanced(
        String query,
        String qName,
        String qDescription,
        String qPdf,
        String operator,            // "AND" ili "OR"
        Integer minPosts,
        Integer maxPosts
) {
    // 1) Normalizacija + transliteracija
    final String qAnyN  = normalizeAndTransliterate(query);
    final String qNameN = normalizeAndTransliterate(qName);
    final String qDescN = normalizeAndTransliterate(qDescription);
    final String qPdfN  = normalizeAndTransliterate(qPdf);

    final boolean anyFieldQuery = qAnyN != null || qNameN != null || qDescN != null || qPdfN != null;

    // 2) Prikupljanje kandidata iz ES
    final LinkedHashSet<GroupESDocument> base = new LinkedHashSet<>();

    if (!anyFieldQuery) {
        groupESRepository.findAll().forEach(base::add);
    } else {
        if (qNameN != null) base.addAll(groupESRepository.findByNameContainingIgnoreCase(qNameN));
        if (qDescN != null) base.addAll(groupESRepository.findByDescriptionContainingIgnoreCase(qDescN));
        if (qPdfN  != null) base.addAll(groupESRepository.findByPdfContentContainingIgnoreCase(qPdfN));
        if (qAnyN  != null) base.addAll(
                groupESRepository.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrPdfContentContainingIgnoreCase(
                        qAnyN, qAnyN, qAnyN)
        );
    }

    // 3) AND/OR filtriranje pomoću helpera
    final List<GroupESDocument> afterText = base.stream()
            .filter(doc -> match(doc, qAnyN, qNameN, qDescN, qPdfN, operator))
            .collect(Collectors.toList());

    // 4) De-dup po ID-u
    final LinkedHashMap<Long, GroupESDocument> byId = new LinkedHashMap<>();
    for (GroupESDocument d : afterText) {
        byId.put(d.getId(), d);
    }
    final List<GroupESDocument> unique = new ArrayList<>(byId.values());
    LOGGER.info("🟢 Pre min/max filtera, kandidati: {}",
    unique.stream().map(g -> g.getName()).toList());


    // 5) Mapiranje u DTO + filtriranje po broju objava
    return unique.stream()
            .map(doc -> {
    // 1) Tekstualni uslovi
    boolean passesText =
        (qNameN == null || containsIgnoreCase(doc.getName(), qNameN)) ||
        (qDescN == null || containsIgnoreCase(doc.getDescription(), qDescN)) ||
        (qPdfN  == null || containsIgnoreCase(doc.getPdfContent(), qPdfN)) ||
        (qAnyN  == null || (
            containsIgnoreCase(doc.getName(), qAnyN) ||
            containsIgnoreCase(doc.getDescription(), qAnyN) ||
            containsIgnoreCase(doc.getPdfContent(), qAnyN)
        ));

    // 2) Broj objava
    long posts = postRepository.countPostsInGroup(doc.getId());
    boolean passesPosts = true;
    if (minPosts != null && posts < minPosts) passesPosts = false;
    if (maxPosts != null && posts > maxPosts) passesPosts = false;

    // 3) Logika prema operatoru
    boolean include;
    if ("AND".equalsIgnoreCase(operator)) {
        include = passesText && passesPosts;
    } else {
        include = passesText || passesPosts;
    }

    if (!include) return null;

    long likes = postRepository.countReactionsInGroupByType(doc.getId(), swt.enums.ReactionType.LIKE);
    double avg = (posts == 0) ? 0.0 : (double) likes / posts;

                return new GroupSearchResultDTO(
                        doc.getId(),
                        doc.getName(),
                        doc.getDescription(),
                        doc.getPdfContent(),
                        (int) posts,
                        avg
                );
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
}

// ------------------ helper funkcije --------------------

private static String normalizeAndTransliterate(String s) {
    if (s == null) return null;
    s = s.trim();
    if (s.isEmpty()) return null;

    // Osnovna transliteracija ćirilice u latinicu
 s = s
    .replace('А','A').replace('а','a')
    .replace('Б','B').replace('б','b')
    .replace('В','V').replace('в','v')
    .replace('Г','G').replace('г','g')
    .replace('Д','D').replace('д','d')
    .replace('Ђ','Đ').replace('ђ','đ')
    .replace('Е','E').replace('е','e')
    .replace('Ж','Ž').replace('ж','ž')
    .replace('З','Z').replace('з','z')
    .replace('И','I').replace('и','i')
    .replace('Ј','J').replace('ј','j')
    .replace('К','K').replace('к','k')
    .replace('Л','L').replace('л','l')
    .replace('М','M').replace('м','m')
    .replace('Н','N').replace('н','n')
    .replace('О','O').replace('о','o')
    .replace('П','P').replace('п','p')
    .replace('Р','R').replace('р','r')
    .replace('С','S').replace('с','s')   // 👈 ovo je bitno za „dogs“
    .replace('Т','T').replace('т','t')
    .replace('У','U').replace('у','u')
    .replace('Ф','F').replace('ф','f')
    .replace('Х','H').replace('х','h')
    .replace('Ц','C').replace('ц','c')
    .replace('Ч','Č').replace('ч','č')
    .replace('Ш','Š').replace('ш','š');

        ;

    return s.toLowerCase();
}

private static boolean containsIgnoreCase(String haystack, String needle) {
    if (haystack == null || needle == null) return false;
    return normalizeAndTransliterate(haystack).contains(normalizeAndTransliterate(needle));
}

// ===============================
// Provera podudaranja za grupe (AND / OR)
// ===============================
private boolean match(GroupESDocument doc,
                      String qAny, String qName, String qDesc, String qPdf,
                      String operator) {

    boolean nameOk = qName == null || containsIgnoreCase(doc.getName(), qName);
    boolean descOk = qDesc == null || containsIgnoreCase(doc.getDescription(), qDesc);
    boolean pdfOk  = qPdf  == null || containsIgnoreCase(doc.getPdfContent(), qPdf);

    boolean anyOk  = qAny == null || (
            containsIgnoreCase(doc.getName(), qAny) ||
            containsIgnoreCase(doc.getDescription(), qAny) ||
            containsIgnoreCase(doc.getPdfContent(), qAny)
    );

    if ("AND".equalsIgnoreCase(operator)) {
        // Svi uslovi moraju da budu zadovoljeni
        return nameOk && descOk && pdfOk && anyOk;
    } else {
        // OR logika: dovoljan je makar jedan pogodak
        boolean anyMatch = false;
        if (qName != null) anyMatch |= nameOk;
        if (qDesc != null) anyMatch |= descOk;
        if (qPdf  != null) anyMatch |= pdfOk;
        if (qAny  != null) anyMatch |= anyOk;

        // Ako nije zadat nijedan filter, vrati sve
        return (qName == null && qDesc == null && qPdf == null && qAny == null) || anyMatch;
    }
}


}
