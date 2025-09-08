package swt.elasticsearch;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "groups")
public class GroupESDocument {

    @Id
    private Long id;
    private String name;
    private String description;
    private String pdfContent;
}
