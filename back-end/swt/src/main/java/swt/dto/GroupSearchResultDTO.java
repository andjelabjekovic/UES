package swt.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class GroupSearchResultDTO {
    private Long id;
    private String name;
    private String description;
    private String pdfContent;      // ako ga koristiš na frontu ostaje
    private Integer postCount;      // novo
    private Double avgLikes;        // novo
}
