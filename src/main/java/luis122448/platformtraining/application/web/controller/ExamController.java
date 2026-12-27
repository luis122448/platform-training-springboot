package luis122448.platformtraining.application.web.controller;

import luis122448.platformtraining.application.domain.model.ExamSubmitModel;
import luis122448.platformtraining.application.domain.service.service.ExamService;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static luis122448.platformtraining.application.web.constant.APIConstant.API_EXAM;

@RestController
@RequestMapping(API_EXAM)
public class ExamController {
    private final ExamService examService;
    public ExamController(ExamService examService) {
        this.examService = examService;
    }
    @GetMapping("/by-course")
    public ResponseEntity<?> findById(@RequestParam(name = "idCourse") Long idCourse) throws GenericObjectServiceException {
        return ResponseEntity.ok(this.examService.findByCourse(idCourse));
    }

    @GetMapping("")
    public ResponseEntity<?> findByExam(@RequestParam(name = "idExam") Long idExam) throws GenericObjectServiceException {
        return ResponseEntity.ok(this.examService.findByExam(idExam));
    }

    @GetMapping("/questions")
    public ResponseEntity<?> findQuestions(@RequestParam(name = "idExam") Long idExam) throws GenericListServiceException {
        return ResponseEntity.ok(this.examService.findQuestions(idExam));
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submit(@RequestParam(name = "idExam") Long idExam,
                                    @RequestBody ExamSubmitModel examSubmitModel) throws GenericObjectServiceException {
        return ResponseEntity.ok(this.examService.submit(idExam, examSubmitModel));
    }

    @GetMapping("/attempts")
    public ResponseEntity<?> findAttempts(@RequestParam(name = "idExam") Long idExam) throws GenericListServiceException {
        return ResponseEntity.ok(this.examService.findAttempts(idExam));
    }
}
