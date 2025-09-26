package swt.elasticsearch;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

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
        // NOVO: broj objava u grupi (koristimo long/int u ES)
    @Field(type = FieldType.Integer)
    private Integer postCount;

}
