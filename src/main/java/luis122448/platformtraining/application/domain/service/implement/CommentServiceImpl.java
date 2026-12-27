package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.CommentModel;
import luis122448.platformtraining.application.domain.service.service.CommentService;
import luis122448.platformtraining.application.persistence.entity.CommentEntity;
import luis122448.platformtraining.application.persistence.entity.CommentVoteEntity;
import luis122448.platformtraining.application.persistence.entity.key.CommentVoteKey;
import luis122448.platformtraining.application.persistence.repository.CommentVoteRepository;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.*;

@Service
public class CommentServiceImpl implements CommentService {

    private static final int MAX_CONTENT_LENGTH = 255;
    // Comment timestamps are stored as local Lima time (column is timestamp without time zone)
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final CommentRepository commentRepository;
    private final CommentVoteRepository commentVoteRepository;
    private final CommentMapper commentMapper;
    private final SecurityContextInitializer securityContextInitializer;

    public CommentServiceImpl(CommentRepository commentRepository, CommentVoteRepository commentVoteRepository, CommentMapper commentMapper, SecurityContextInitializer securityContextInitializer) {
        this.commentRepository = commentRepository;
        this.commentVoteRepository = commentVoteRepository;
        this.commentMapper = commentMapper;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Override
    public ApiResponseList<CommentModel> findByIdClass(Long idClass) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        List<CommentModel> commentModelList = this.commentMapper.toCommentModelList(this.commentRepository.findByIdClass(idCompany, idClass));
        commentModelList.forEach(commentModel ->
                commentModel.setCommentModelList(this.commentMapper.toCommentModelList(this.commentRepository.findByIdCommentRef(idCompany, commentModel.getIdComment()))));

        // Attach the current user's vote to every comment and reply (single query)
        List<CommentModel> all = new ArrayList<>(commentModelList);
        commentModelList.forEach(commentModel -> all.addAll(commentModel.getCommentModelList()));
        Map<Long, Integer> votes = new HashMap<>();
        if (!all.isEmpty()) {
            this.commentVoteRepository.findByIdCompanyAndIdUserAndIdCommentIn(idCompany, securityContextInitializer.getIdUser(),
                            all.stream().map(CommentModel::getIdComment).toList())
                    .forEach(vote -> votes.put(vote.getIdComment(), vote.getVote()));
        }
        all.forEach(commentModel -> commentModel.setUserVote(votes.getOrDefault(commentModel.getIdComment(), 0)));
        return new ApiResponseList<CommentModel>(Optional.of(commentModelList));
    }

    @Override
    public ApiResponseObject<CommentModel> update(Long idComment, Integer likeComment, Integer dislikeComment) throws GenericObjectServiceException {
        return update(idComment, likeComment, dislikeComment, null);
    }

    // Legacy route: likeComment/dislikeComment > 0 map to a vote; < 0 removes the current like/dislike
    @Override
    @Transactional
    public ApiResponseObject<CommentModel> update(Long idComment, Integer likeComment, Integer dislikeComment, String markdownContent) throws GenericObjectServiceException {
        CommentEntity commentEntity = findActive(idComment);
        if (StringUtils.hasText(markdownContent)) {
            if (!securityContextInitializer.getIdUser().equals(commentEntity.getRegisterUser())) {
                throw new GenericObjectServiceException("Solo puedes editar tus propios comentarios");
            }
            commentEntity.setMarkdownContent(validContent(markdownContent));
            this.commentRepository.save(commentEntity);
        }
        int like = nullToZero(likeComment);
        int dislike = nullToZero(dislikeComment);
        int current = currentVote(commentEntity);
        if (like > 0) {
            applyVote(commentEntity, 1);
        } else if (dislike > 0) {
            applyVote(commentEntity, -1);
        } else if (like < 0 && current == 1) {
            applyVote(commentEntity, 1);
        } else if (dislike < 0 && current == -1) {
            applyVote(commentEntity, -1);
        }
        return new ApiResponseObject<CommentModel>(Optional.of(toModel(commentEntity)));
    }

    @Override
    @Transactional
    public ApiResponseObject<CommentModel> vote(Long idComment, Integer vote) throws GenericObjectServiceException {
        if (vote == null || (vote != 1 && vote != -1)) {
            throw new GenericObjectServiceException("El voto debe ser 1 o -1");
        }
        CommentEntity commentEntity = findActive(idComment);
        applyVote(commentEntity, vote);
        return new ApiResponseObject<CommentModel>(Optional.of(toModel(commentEntity)));
    }

    // Toggle: no vote -> add; same vote -> remove; opposite vote -> switch. Counters never go below 0.
    private void applyVote(CommentEntity commentEntity, int vote) {
        CommentVoteKey key = new CommentVoteKey(commentEntity.getIdCompany(), commentEntity.getIdComment(), securityContextInitializer.getIdUser());
        Optional<CommentVoteEntity> existing = this.commentVoteRepository.findById(key);
        if (existing.isEmpty()) {
            this.commentVoteRepository.save(CommentVoteEntity.builder()
                    .idCompany(key.getIdCompany()).idComment(key.getIdComment()).idUser(key.getIdUser()).vote(vote).build());
            adjust(commentEntity, vote, 1);
        } else if (existing.get().getVote() == vote) {
            this.commentVoteRepository.delete(existing.get());
            adjust(commentEntity, vote, -1);
        } else {
            CommentVoteEntity voteEntity = existing.get();
            adjust(commentEntity, voteEntity.getVote(), -1);
            voteEntity.setVote(vote);
            this.commentVoteRepository.save(voteEntity);
            adjust(commentEntity, vote, 1);
        }
        this.commentRepository.save(commentEntity);
    }

    private static void adjust(CommentEntity commentEntity, int vote, int delta) {
        if (vote == 1) {
            commentEntity.setLikeComment(Math.max(0, nullToZero(commentEntity.getLikeComment()) + delta));
        } else {
            commentEntity.setDislikeComment(Math.max(0, nullToZero(commentEntity.getDislikeComment()) + delta));
        }
    }

    private int currentVote(CommentEntity commentEntity) {
        return this.commentVoteRepository.findById(new CommentVoteKey(commentEntity.getIdCompany(), commentEntity.getIdComment(), securityContextInitializer.getIdUser()))
                .map(CommentVoteEntity::getVote).orElse(0);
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

    // Full comment (author username/photo from DB) plus the current user's vote
    private CommentModel toModel(CommentEntity entity) {
        Optional<CommentModel> stored = this.commentRepository.findDtoById(entity.getIdCompany(), entity.getIdComment())
                .map(this.commentMapper::toCommentModel);
        if (stored.isPresent()) {
            CommentModel model = stored.get();
            model.setCommentModelList(List.of());
            model.setUserVote(currentVote(entity));
            return model;
        }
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
        model.setUserVote(0);
        return model;
    }
}
