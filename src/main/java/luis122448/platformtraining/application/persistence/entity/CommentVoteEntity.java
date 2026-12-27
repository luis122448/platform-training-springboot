package luis122448.platformtraining.application.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import luis122448.platformtraining.application.persistence.entity.key.CommentVoteKey;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(CommentVoteKey.class)
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(schema = "public", name = "TBL_COMMENT_VOTE")
public class CommentVoteEntity {

    @Id
    @Column(name = "ID_COMPANY", nullable = false)
    private Long idCompany;
    @Id
    @Column(name = "ID_COMMENT", nullable = false)
    private Long idComment;
    @Id
    @Column(name = "ID_USER", nullable = false)
    private Long idUser;
    // -1 = dislike, 1 = like
    @Column(nullable = false)
    private Integer vote;
    @CreatedDate
    private LocalDateTime createAt;
    @LastModifiedDate
    private LocalDateTime updateAt;
}
