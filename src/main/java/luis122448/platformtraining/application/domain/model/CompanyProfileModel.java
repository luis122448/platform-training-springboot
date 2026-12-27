package luis122448.platformtraining.application.domain.model;

import luis122448.platformtraining.application.persistence.entity.CompanyProfileEntity;

// Public view of the company profile (no auditing fields)
public record CompanyProfileModel(
        Long idCompany, String tradeName, String legalName, String ruc, String tagline, String description,
        String mission, String vision, Integer yearsInMarket, Integer modulesCount, String clientsLabel,
        String sectors, String address, String city, String phones, String whatsapp, String email,
        String website, String statusPageUrl, String supportUrl, String facebookUrl, String youtubeUrl,
        String tiktokUrl, String linkedinUrl, String instagramUrl, String urlLogo) {

    public static CompanyProfileModel of(CompanyProfileEntity e) {
        return new CompanyProfileModel(e.getIdCompany(), e.getTradeName(), e.getLegalName(), e.getRuc(),
                e.getTagline(), e.getDescription(), e.getMission(), e.getVision(), e.getYearsInMarket(),
                e.getModulesCount(), e.getClientsLabel(), e.getSectors(), e.getAddress(), e.getCity(),
                e.getPhones(), e.getWhatsapp(), e.getEmail(), e.getWebsite(), e.getStatusPageUrl(),
                e.getSupportUrl(), e.getFacebookUrl(), e.getYoutubeUrl(), e.getTiktokUrl(), e.getLinkedinUrl(),
                e.getInstagramUrl(), e.getUrlLogo());
    }
}
