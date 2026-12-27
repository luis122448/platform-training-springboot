package luis122448.platformtraining.application.domain.service.service;

import luis122448.platformtraining.application.domain.model.ExamModel;
import luis122448.platformtraining.application.domain.model.ExamSubmitModel;
import luis122448.platformtraining.application.domain.model.QuestionModel;
import luis122448.platformtraining.application.domain.model.UserExamModel;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;

public interface ExamService {
    ApiResponseObject<ExamModel> findByCourse(Long idCourse) throws GenericObjectServiceException;
    ApiResponseObject<ExamModel> findByExam(Long idExam) throws GenericObjectServiceException;
    ApiResponseList<QuestionModel> findQuestions(Long idExam) throws GenericListServiceException;
    ApiResponseObject<UserExamModel> submit(Long idExam, ExamSubmitModel examSubmitModel) throws GenericObjectServiceException;
    ApiResponseList<UserExamModel> findAttempts(Long idExam) throws GenericListServiceException;
}
