package luis122448.platformtraining.application.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import luis122448.platformtraining.security.authentication.auditing.AuditingEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

// Organization behind the academy (1:1 with TBL_COMPANY): name, contact, social links and key figures
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(schema = "public", name = "TBL_COMPANY_PROFILE")
public class CompanyProfileEntity extends AuditingEntity {

    @Id
    @Column(name = "ID_COMPANY", nullable = false)
    private Long idCompany;
    private String tradeName;
    private String legalName;
    private String ruc;
    private String tagline;
    private String description;
    private String mission;
    private String vision;
    private Integer yearsInMarket;
    private Integer modulesCount;
    private String clientsLabel;
    private String sectors;
    private String address;
    private String city;
    private String phones;
    private String whatsapp;
    private String email;
    private String website;
    private String statusPageUrl;
    private String supportUrl;
    private String facebookUrl;
    private String youtubeUrl;
    private String tiktokUrl;
    private String linkedinUrl;
    private String instagramUrl;
    private String urlLogo;
}
