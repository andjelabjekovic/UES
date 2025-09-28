package swt.elasticsearch;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "posts")
public class PostESDocument {
    @Id
    private Long id;
    private String title;
    private String text;
    private String pdfContent; // tekst iz PDF-a
    private Integer totalLikes;
}
