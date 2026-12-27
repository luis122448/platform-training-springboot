package luis122448.platformtraining.application.persistence.entity.key;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserModuleKey implements Serializable {
        private Long idCompany;
        private Long idUser;
        private Long idModule;
}
