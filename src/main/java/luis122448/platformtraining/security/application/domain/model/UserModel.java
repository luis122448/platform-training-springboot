package luis122448.platformtraining.security.application.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@ToString(exclude = {"encode", "secretCode"})
public class UserModel {
    private Long idCompany;
    private Long idUser;
    private String company;
    private String username;
    @JsonIgnore
    private String encode;
    private Integer nivel;
    @JsonIgnore
    private String secretCode;
    private String role;
    private String name;
    private String lastName;
    private String urlPhoto;
    private String email;
    private String address;
    private String phone;
    private String comment;
    private LocalDate registdate;
    private LocalDate expiredate;
    private String status;

}
