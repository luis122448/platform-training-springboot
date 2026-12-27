package luis122448.platformtraining.application.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import luis122448.platformtraining.application.persistence.entity.key.UserExamKey;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

// tbl_user_exam has audit columns but no status column, so it does not extend AuditingEntity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(UserExamKey.class)
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(schema = "public", name = "TBL_USER_EXAM")
public class UserExamEntity {

    @Id
    @Column(name = "ID_COMPANY", nullable = false)
    private Long idCompany;
    @Id
    @Column(name = "ID_USER", nullable = false)
    private Long idUser;
    @Id
    @Column(name = "ID_EXAM", nullable = false)
    private Long idExam;
    @Id
    @Column(name = "ATTEMPT", nullable = false)
    private Integer attempt;
    @Column(nullable = false)
    private Integer score;
    @Column(name = "MAX_SCORE", nullable = false)
    private Integer maxScore;
    @Column(name = "CORRECT_ANSWERS", nullable = false)
    private Integer correctAnswers;
    @Column(name = "TOTAL_QUESTIONS", nullable = false)
    private Integer totalQuestions;
    @Column(nullable = false)
    private Boolean approved;
    private LocalDateTime startAt;
    private LocalDateTime finishAt;
    @CreatedBy
    private Long createBy;
    @LastModifiedBy
    private Long updateBy;
    @CreatedDate
    private LocalDateTime createAt;
    @LastModifiedDate
    private LocalDateTime updateAt;

}
