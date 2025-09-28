package swt.service;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.beans.factory.annotation.Autowired;
import swt.repository.PostESRepository;
import swt.elasticsearch.PostESDocument;
import java.text.Normalizer;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import swt.dto.PostDataDTO;
import swt.dto.PostSearchResultDTO;
import swt.enums.ReactionType;
import swt.exception.ItemNotFoundException;
import swt.exception.FieldBlankException;
import swt.exception.UnauthorizedEditException;
import swt.model.Post;
import swt.model.Reaction;
import swt.model.User;
import swt.repository.PostRepository;
import swt.repository.ReactionRepository;
import swt.util.DataMapper;
import java.util.Map;


import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository repository;
    private final ReactionRepository reactionRepository;
    private final PostRepository postRepository;
    private final MinioService minioService;

    private static final Logger LOGGER = LogManager.getLogger(PostService.class);

    @Autowired
    private PostESRepository postESRepository;

     

    // ===============================
    // Pretraga objava prema zadatim parametrima
    // ===============================
    public List<PostSearchResultDTO> searchPosts(
            String titleQuery,
            String textQuery,
            String pdfQuery,
            Integer minLikes,
            Integer maxLikes,
            String operator // "AND" ili "OR"
    ) {
        // --- Pretprocesiranje: normalize (lowercase + uklanjanje dijakritike, ćirilica→latinica ako zatreba)
        String nTitle = normalize(titleQuery);
        String nText = normalize(textQuery);
        String nPdf = normalize(pdfQuery);

        // --- Učitavanje svih dokumenata iz ES (može se kasnije optimizovati custom queryjem)
        Iterable<PostESDocument> all = postESRepository.findAll();
        List<PostESDocument> candidates = new ArrayList<>();
        all.forEach(candidates::add);

        // --- Filtar
        return candidates.stream()
                .filter(p -> match(p, nTitle, nText, nPdf, minLikes, maxLikes, operator))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
// ===============================
// Provera da li dokument zadovoljava kriterijume
// ===============================
private boolean match(PostESDocument p, String nTitle, String nText, String nPdf,
                      Integer minLikes, Integer maxLikes, String operator) {

    boolean titleOk = isMatch(p.getTitle(), nTitle);
    boolean textOk  = isMatch(p.getText(), nText);
    boolean pdfOk   = isMatch(p.getPdfContent(), nPdf);

    boolean likeOk = true;
    if (minLikes != null && p.getTotalLikes() < minLikes) likeOk = false;
    if (maxLikes != null && p.getTotalLikes() > maxLikes) likeOk = false;

    // Kombinacija prema operatoru
    if ("AND".equalsIgnoreCase(operator)) {
        return likeOk &&
               (nTitle == null || titleOk) &&
               (nText  == null || textOk) &&
               (nPdf   == null || pdfOk);
    } else { // OR
        boolean anyMatch = false;

        if (nTitle != null) anyMatch |= titleOk;
        if (nText  != null) anyMatch |= textOk;
        if (nPdf   != null) anyMatch |= pdfOk;

        // u OR dodajemo i likeOk kao jedan od uslova
        if (minLikes != null || maxLikes != null) {
            anyMatch |= likeOk;
        }

        return anyMatch;
    }
}


    // ===============================
    // Pomoćna funkcija: provera podudaranja
    // ===============================
    private boolean isMatch(String fieldValue, String query) {
        if (query == null || query.isBlank()) return true;
        if (fieldValue == null) return false;
        return normalize(fieldValue).contains(query);
    }



// ===============================
// Normalizacija stringa (uključuje ćirilica→latinica)
// ===============================
private static final Map<Character, String> CYR_TO_LAT = Map.ofEntries(
    Map.entry('а', "a"),
    Map.entry('б', "b"),
    Map.entry('в', "v"),
    Map.entry('г', "g"),
    Map.entry('д', "d"),
    Map.entry('ђ', "dj"),
    Map.entry('е', "e"),
    Map.entry('ж', "z"),
    Map.entry('з', "z"),
    Map.entry('и', "i"),
    Map.entry('ј', "j"),
    Map.entry('к', "k"),
    Map.entry('л', "l"),
    Map.entry('љ', "lj"),
    Map.entry('м', "m"),
    Map.entry('н', "n"),
    Map.entry('њ', "nj"),
    Map.entry('о', "o"),
    Map.entry('п', "p"),
    Map.entry('р', "r"),
    Map.entry('с', "s"),
    Map.entry('т', "t"),
    Map.entry('ћ', "c"),
    Map.entry('у', "u"),
    Map.entry('ф', "f"),
    Map.entry('х', "h"),
    Map.entry('ц', "c"),
    Map.entry('ч', "c"),
    Map.entry('џ', "dz"),
    Map.entry('ш', "s")
);

private String normalize(String s) {
    if (s == null) return null;

    // Sve u mala slova
    String lower = s.toLowerCase(Locale.ROOT);

    // Transliterator ćirilice → latinice
    StringBuilder sb = new StringBuilder();
    for (char c : lower.toCharArray()) {
        sb.append(CYR_TO_LAT.getOrDefault(c, String.valueOf(c)));
    }

    // Uklanjanje dijakritike (č, ć, š → c, s itd.)
    String decomposed = Normalizer.normalize(sb.toString(), Normalizer.Form.NFD);
    return decomposed.replaceAll("\\p{M}", "");
}


    // ===============================
    // Konverzija u DTO
    // ===============================
    private PostSearchResultDTO toDTO(PostESDocument p) {
        return PostSearchResultDTO.builder()
                .id(p.getId())
                .title(p.getTitle())
                .content(p.getText())
                .totalLikes(p.getTotalLikes())
                .build();
    }
    public List<PostESDocument> searchPosts(String query) {
        return postESRepository
                .findByTitleContainingIgnoreCaseOrTextContainingIgnoreCaseOrPdfContentContainingIgnoreCase(query, query, query);
    }
   // ===============================
// Racunanje ukupnog broja lajkova + LOG
// ===============================
private int calculateTotalLikes(Post post) {
    int postLikes = (int) post.getReactions().stream()
            .filter(r -> r.getType() == ReactionType.LIKE)
            .count();

    int commentLikes = post.getComments().stream()
            .mapToInt(c -> (int) c.getReactions().stream()
                    .filter(r -> r.getType() == ReactionType.LIKE)
                    .count())
            .sum();

    LOGGER.info("🟢 Izračunati lajkovi za post {} -> postLikes={}, commentLikes={}",
            post.getId(), postLikes, commentLikes);

    return postLikes + commentLikes;
}


// ===============================
// Ažuriranje totalLikes u ES + LOG
// ===============================
private void updateTotalLikesInES(Post post) {
    PostESDocument doc = postESRepository.findById(post.getId())
            .orElseThrow(() -> new RuntimeException("Post not found in ES"));

    int total = calculateTotalLikes(post);
    doc.setTotalLikes(total);

    LOGGER.info("🟢 updateTotalLikesInES -> Post {} sada ima ukupno {} lajkova", 
            post.getId(), total);

    postESRepository.save(doc);
}


   /* public String createPost(String postContent, Principal authUser) {

        if (postContent.isBlank()) {
            throw new FieldBlankException("Post content");
        }

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        var post = Post.builder()
                .content(postContent)
                .creationTime(LocalDateTime.now())
                .user(user)
                .build();

        var postId = postRepository.save(post).getId();

        LOGGER.info("User {} created post with id {}", user.getUsername(), postId);
        return "Post created successfully";
    }*/
   public String createPost(String content, MultipartFile pdf, Principal authUser) {
    if (content == null || content.isBlank()) {
        throw new FieldBlankException("Post content");
    }
    if (pdf == null || pdf.isEmpty()) {
        throw new FieldBlankException("PDF document is required");
    }

    var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

    String pdfUrl = minioService.upload(pdf, "posts");

    // 1. Parsiranje PDF teksta
    String pdfText = extractPdfText(pdf);

    var post = Post.builder()
            .content(content)
            .pdfUrl(pdfUrl)
            .creationTime(LocalDateTime.now())
            .user(user)
            .build();

    postRepository.save(post);

    // 2. Index u Elasticsearch
    PostESDocument postES = PostESDocument.builder()
            .id(post.getId())
            .title("Post by " + user.getUsername()) // ili ubaci poseban title ako imas
            .text(content)
            .pdfContent(pdfText)
            .totalLikes(0)  
            .build();

    postESRepository.save(postES);

    LOGGER.info("User {} created post with PDF", user.getUsername());

    return "Post with PDF created successfully";
}
    private String extractPdfText(MultipartFile pdf) {
    try (var inputStream = pdf.getInputStream();
         var document = org.apache.pdfbox.pdmodel.PDDocument.load(inputStream)) {

        org.apache.pdfbox.text.PDFTextStripper stripper = new org.apache.pdfbox.text.PDFTextStripper();
        return stripper.getText(document);

    } catch (Exception e) {
        throw new RuntimeException("Failed to extract text from PDF", e);
    }
}



    private Post getPost(Long postId, UsernamePasswordAuthenticationToken authUser) {

        var user = (User) authUser.getPrincipal();

        var post = repository.findById(postId).orElseThrow(() -> new ItemNotFoundException("Post"));
        if (!post.getUser().getUsername().equals(user.getUsername())) {
            throw new UnauthorizedEditException("post");
        }
        return post;
    }

    public String editPost(Long postId, String postContent, Principal authUser) {

        if (postContent.isBlank()) {
            throw new FieldBlankException("Post content");
        }

        var post = getPost(postId, (UsernamePasswordAuthenticationToken) authUser);
        post.setContent(postContent);
        repository.save(post);

        LOGGER.info("User {} edited post with id {}", post.getUser().getUsername(), postId);
        return "Post edited successfully";
    }

    public String deletePost(Long postId, Principal authUser) {

        var post = getPost(postId, (UsernamePasswordAuthenticationToken) authUser);
        repository.delete(post);

        LOGGER.info("User {} deleted post with id {}", post.getUser().getUsername(), postId);
        return "Post deleted successfully";
    }

    public String addReactionToPost(Long postId, ReactionType type, Principal authUser) {

    var post = repository.findById(postId)
            .orElseThrow(() -> new ItemNotFoundException("Post"));

    var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

    Long[] reactionId = { null };

    // Ako korisnik već ima reakciju – update; inače kreiramo novu
    post.getReactions().stream()
            .filter(r -> r.getUser().getUsername().equals(user.getUsername()))
            .findFirst()
            .ifPresentOrElse(
                    r -> {
                        r.setType(type);
                        r.setTimestamp(LocalDate.now());
                        reactionRepository.save(r);
                        reactionId[0] = r.getId();
                    },
                    () -> {
                        var newReaction = Reaction.builder()
                                .type(type)
                                .timestamp(LocalDate.now())
                                .post(post)
                                .user(user)
                                .build();
                        reactionId[0] = reactionRepository.save(newReaction).getId();
                    }
            );

    // 🔥 LOG – proverimo reakcije iz baze
    var allReactionsForPost = reactionRepository.findAll().stream()
            .filter(r -> r.getPost() != null && r.getPost().getId().equals(postId))
            .map(r -> r.getType() + " by " + r.getUser().getUsername())
            .toList();

    LOGGER.info("🟢 Reakcije u bazi za post {}: {}", postId, allReactionsForPost);

    // 🔥 Ažuriramo broj lajkova u ES
    updateTotalLikesInES(post);

    LOGGER.info("🟢 Nakon reakcije, broj lajkova u ES bi trebao biti ažuriran za post {}", postId);

    LOGGER.info("User {} added reaction with id {} to post with id {}",
            user.getUsername(), reactionId[0], postId);

    return "Successfully reacted to post";
}




    public List<PostDataDTO> getUserPosts(Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        LOGGER.info("User {} requested his posts", user.getUsername());
        return DataMapper.getPostDTOs(repository.findAllByUser(user));
    }

    public Object getPosts(Principal authUser) {

        var user = (User) ((UsernamePasswordAuthenticationToken) authUser).getPrincipal();

        LOGGER.info("User {} requested all posts", user.getUsername());
        return DataMapper.getPostDTOs(repository.findPosts());
    }
}
