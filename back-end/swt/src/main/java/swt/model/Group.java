package swt.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "_group")
public class Group {
    @Id
    @GeneratedValue
    private Long id;
    private String name;
    private String description;
    private LocalDateTime creationDate;
    private Boolean isSuspended;
    private String suspendedReason;
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GroupAdmin> groupAdmins;
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GroupRequest> users;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Post> posts;
    //pdf
    @Column(name = "pdf_url", length = 2048) // <<< OVO UBACI OVDE
    private String pdfUrl;
}
