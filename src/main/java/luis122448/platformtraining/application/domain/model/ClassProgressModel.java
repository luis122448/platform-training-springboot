package luis122448.platformtraining.application.domain.model;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Body of POST /users-class/progress, sent by the video player every ~10 s while playing and on
 * pause/seek/end/page hide. Only raw observations are accepted: the percent and the completed flag
 * are computed by the backend from the merged watched ranges.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassProgressModel {
    private Long idClass;
    // Playhead (seconds): becomes the resume position
    private BigDecimal currentTime;
    // Duration reported by the player; used only when tbl_class.duration is unknown
    private BigDecimal duration;
    // Played intervals [[start, end], ...] in seconds (cumulative or partial: they are merged)
    private List<List<Double>> watchedRanges;
}
