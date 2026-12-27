package luis122448.platformtraining.application.domain.model;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// GET /module/progress: everything the home page needs in one call
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgressSummaryModel {

    // Overall = average progress of every lesson of the user's courses
    private BigDecimal advance;
    private Integer totalClasses;
    private Integer finishedClasses;
    private Integer totalCourses;
    private List<ModuleProgress> modules;
    // Class to resume ("Continuar donde lo dejaste"), null when there is nothing to watch
    private ResumeClass resume;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ModuleProgress {
        private Long idModule;
        // Average of its courses' advance
        private BigDecimal advance;
        private Integer courses;
        private Integer totalClasses;
        private Integer finishedClasses;
        private Boolean begin;
        private Boolean finalized;
        private List<CourseProgress> courseList;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CourseProgress {
        private Long idCourse;
        private String title;
        // Average of its lessons' percent
        private BigDecimal advance;
        private Integer totalClasses;
        private Integer finishedClasses;
        private Boolean begin;
        private Boolean finalized;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResumeClass {
        private Long idClass;
        private Long idCourse;
        private Long idModule;
        private String title;
        private String courseTitle;
        private String urlImage;
        private BigDecimal progressPercent;
        private BigDecimal lastPositionSeconds;
        private Integer duration;
        private LocalDateTime lastWatchedAt;
        // true: a class in progress or the next one of a started course; false: nothing started yet
        private Boolean resume;
    }
}
