package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.TeacherModel;
import luis122448.platformtraining.application.domain.service.service.TeacherService;
import luis122448.platformtraining.application.persistence.entity.key.TeacherKey;
import luis122448.platformtraining.application.persistence.mapper.TeacherMapper;
import luis122448.platformtraining.application.persistence.repository.TeacherRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final TeacherMapper teacherMapper;
    private final SecurityContextInitializer securityContextInitializer;

    public TeacherServiceImpl(TeacherRepository teacherRepository, TeacherMapper teacherMapper, SecurityContextInitializer securityContextInitializer) {
        this.teacherRepository = teacherRepository;
        this.teacherMapper = teacherMapper;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Override
    public ApiResponseObject<TeacherModel> findByIdTeacher(Long idTeacher) throws GenericObjectServiceException {
        TeacherModel teacherModel = this.teacherMapper.toTeacherModel(this.teacherRepository.findById(new TeacherKey(securityContextInitializer.getIdCompany(), idTeacher)).orElseThrow());
        return new ApiResponseObject<TeacherModel>(Optional.of(teacherModel));
    }

    @Override
    public ApiResponseObject<TeacherModel> save(TeacherModel teacherModel) throws GenericObjectServiceException {
        return null;
    }

    @Override
    public ApiResponseObject<TeacherModel> update(TeacherModel teacherModel) throws GenericObjectServiceException {
        return null;
    }

    @Override
    public ApiResponseObject<TeacherModel> delete(TeacherKey teacherKey) throws GenericObjectServiceException {
        return null;
    }

}
