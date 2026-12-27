package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.CommentModel;
import luis122448.platformtraining.application.domain.service.service.CommentService;
import luis122448.platformtraining.application.persistence.entity.CommentEntity;
import luis122448.platformtraining.application.persistence.entity.enums.TypeCommentEnum;
import luis122448.platformtraining.application.persistence.entity.key.CommentKey;
import luis122448.platformtraining.application.persistence.mapper.CommentMapper;
import luis122448.platformtraining.application.persistence.repository.CommentRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class CommentServiceImpl implements CommentService {

    private static final int MAX_CONTENT_LENGTH = 255;
    // Comment timestamps are stored as local Lima time (column is timestamp without time zone)
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final SecurityContextInitializer securityContextInitializer;

    public CommentServiceImpl(CommentRepository commentRepository, CommentMapper commentMapper, SecurityContextInitializer securityContextInitializer) {
        this.commentRepository = commentRepository;
        this.commentMapper = commentMapper;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Override
    public ApiResponseList<CommentModel> findByIdClass(Long idClass) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        List<CommentModel> commentModelList = this.commentMapper.toCommentModelList(this.commentRepository.findByIdClass(idCompany, idClass));
        commentModelList.forEach(commentModel ->
                commentModel.setCommentModelList(this.commentMapper.toCommentModelList(this.commentRepository.findByIdCommentRef(idCompany, commentModel.getIdComment()))));
        return new ApiResponseList<CommentModel>(Optional.of(commentModelList));
    }

    @Override
    public ApiResponseObject<CommentModel> update(Long idComment, Integer likeComment, Integer dislikeComment) throws GenericObjectServiceException {
        return update(idComment, likeComment, dislikeComment, null);
    }

    @Override
    public ApiResponseObject<CommentModel> update(Long idComment, Integer likeComment, Integer dislikeComment, String markdownContent) throws GenericObjectServiceException {
        CommentEntity commentEntity = findActive(idComment);
        // Each call adds or removes at most one vote
        commentEntity.setLikeComment(Math.max(0, nullToZero(commentEntity.getLikeComment()) + clampVote(likeComment)));
        commentEntity.setDislikeComment(Math.max(0, nullToZero(commentEntity.getDislikeComment()) + clampVote(dislikeComment)));
        if (StringUtils.hasText(markdownContent)) {
            if (!securityContextInitializer.getIdUser().equals(commentEntity.getRegisterUser())) {
                throw new GenericObjectServiceException("Solo puedes editar tus propios comentarios");
            }
            commentEntity.setMarkdownContent(validContent(markdownContent));
        }
        this.commentRepository.save(commentEntity);
        return new ApiResponseObject<CommentModel>(Optional.of(toModel(commentEntity)));
    }

    @Override
    public ApiResponseObject<CommentModel> save(Long idCommentRef, CommentModel commentModel) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long ref = (idCommentRef == null || idCommentRef == 0L) ? null : idCommentRef;
        if (commentModel.getIdClass() == null) {
            throw new GenericObjectServiceException("La clase del comentario es obligatoria");
        }
        if (ref != null) {
            findActive(ref);
        }
        TypeCommentEnum typeComment = commentModel.getTypeComment() != null
                ? commentModel.getTypeComment()
                : (ref == null ? TypeCommentEnum.QUEST : TypeCommentEnum.RESPONSE);
        CommentEntity commentEntity = CommentEntity.builder()
                .idCompany(idCompany)
                .idComment(null)
                .idClass(commentModel.getIdClass())
                .typeComment(typeComment)
                .registerUser(securityContextInitializer.getIdUser())
                .registerDate(LocalDateTime.now(LIMA).truncatedTo(ChronoUnit.SECONDS))
                .likeComment(0)
                .dislikeComment(0)
                .markdownContent(validContent(commentModel.getMarkdownContent()))
                .idCommentRef(ref)
                .build();
        commentEntity.setStatus("Y");
        CommentEntity saved = this.commentRepository.save(commentEntity);
        return new ApiResponseObject<CommentModel>(Optional.of(toModel(saved)));
    }

    @Override
    public ApiResponseObject<CommentModel> delete(Long idComment) throws GenericObjectServiceException {
        CommentEntity commentEntity = findActive(idComment);
        if (!securityContextInitializer.getIdUser().equals(commentEntity.getRegisterUser())) {
            throw new GenericObjectServiceException("Solo puedes eliminar tus propios comentarios");
        }
        // Soft delete: replies keep their FK and stop being listed
        commentEntity.setStatus("N");
        this.commentRepository.save(commentEntity);
        return new ApiResponseObject<CommentModel>(Optional.empty());
    }

    private CommentEntity findActive(Long idComment) throws GenericObjectServiceException {
        return this.commentRepository.findById(new CommentKey(securityContextInitializer.getIdCompany(), idComment))
                .filter(comment -> "Y".equals(comment.getStatus()))
                .orElseThrow(() -> new GenericObjectServiceException("El comentario no existe"));
    }

    private static String validContent(String markdownContent) throws GenericObjectServiceException {
        if (!StringUtils.hasText(markdownContent)) {
            throw new GenericObjectServiceException("El comentario no puede estar vacío");
        }
        if (markdownContent.length() > MAX_CONTENT_LENGTH) {
            throw new GenericObjectServiceException("El comentario no puede superar los " + MAX_CONTENT_LENGTH + " caracteres");
        }
        return markdownContent;
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    private static int clampVote(Integer value) {
        return value == null ? 0 : Math.max(-1, Math.min(1, value));
    }

    private CommentModel toModel(CommentEntity entity) {
        CommentModel model = new CommentModel();
        model.setIdComment(entity.getIdComment());
        model.setIdClass(entity.getIdClass());
        model.setTypeComment(entity.getTypeComment());
        model.setRegisterUser(entity.getRegisterUser());
        model.setUsername(securityContextInitializer.getUsername());
        model.setRegisterDate(entity.getRegisterDate());
        model.setLikeComment(entity.getLikeComment());
        model.setDislikeComment(entity.getDislikeComment());
        model.setMarkdownContent(entity.getMarkdownContent());
        model.setCommentModelList(List.of());
        return model;
    }
}
