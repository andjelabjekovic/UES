package swt.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PostSearchResultDTO {
    private Long id;
    private String title;
    private String content;
    private Integer totalLikes;
}
