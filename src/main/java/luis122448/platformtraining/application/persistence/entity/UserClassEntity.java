package luis122448.platformtraining.application.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import luis122448.platformtraining.security.authentication.auditing.AuditingEntity;
import luis122448.platformtraining.application.persistence.entity.key.UserClassKey;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@IdClass(UserClassKey.class)
@EntityListeners(AuditingEntityListener.class)
@Builder
@Entity
@Table(schema = "public", name = "TBL_USER_CLASS")
public class UserClassEntity extends AuditingEntity {

    @Id
    @Column(name = "ID_COMPANY", nullable = false)
    private Long idCompany;
    @Id
    @Column(name = "ID_USER", nullable = false)
    private Long idUser;
    @Id
    @Column(name = "ID_CLASS", nullable = false)
    private Long idClass;
    // Audit
    @Column(name = "USER_REGISTER")
    private Long userRegister;
    private LocalDate registerDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate expirationDate;
    // Stats
    private Boolean locked;
    private Boolean begin;
    private Boolean progress;
    private Boolean finalized;
    // Progress percent 0-100 computed from watchedRanges (100 once finalized)
    private BigDecimal advance;
    // Legacy resume position, kept equal to lastPositionSeconds
    private BigDecimal requiredTime;
    // Viewing progress (08-class-progress.sql)
    private BigDecimal lastPositionSeconds;
    // Merged, sorted, non-overlapping [[start, end], ...] in seconds
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<List<Double>> watchedRanges;
    private BigDecimal watchedSeconds;
    private LocalDateTime completedAt;
    private LocalDateTime lastWatchedAt;

}
