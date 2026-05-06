package com.nearjobs.user.domain;

import com.nearjobs.common.audit.Auditable;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Employer-specific profile. Verified employers may post jobs directly;
 * unverified employers' jobs require admin approval before going live.
 */
@Entity
@Table(name = "employer_profiles", indexes = {
        @Index(name = "idx_employer_company_e", columnList = "company_name"),
        @Index(name = "idx_employer_city_e",    columnList = "city"),
        @Index(name = "idx_employer_verified_e",columnList = "verified")
})
public class EmployerProfile extends Auditable {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName;

    @Column(name = "company_logo_url", length = 500)
    private String companyLogoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "company_size", length = 20)
    private CompanySize companySize;

    @Column(length = 120) private String industry;
    @Column(length = 255) private String website;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "gst_number", length = 20)
    private String gstNumber;

    @Column(nullable = false)
    private boolean verified = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "verification_documents", columnDefinition = "jsonb")
    private List<Map<String, Object>> verificationDocuments = new ArrayList<>();

    @Column(name = "primary_location", columnDefinition = "geography(Point,4326)")
    private Point primaryLocation;

    @Column(length = 500) private String address;
    @Column(length = 120) private String city;
    @Column(length = 120) private String state;
    @Column(length = 120) private String country;
    @Column(length = 20)  private String pincode;

    // ---- getters / setters ----
    public UUID getId()                                  { return id; }
    public void setId(final UUID id)                     { this.id = id; }
    public User getUser()                                { return user; }
    public void setUser(final User user)                 { this.user = user; }
    public String getCompanyName()                       { return companyName; }
    public void setCompanyName(final String n)           { this.companyName = n; }
    public String getCompanyLogoUrl()                    { return companyLogoUrl; }
    public void setCompanyLogoUrl(final String u)        { this.companyLogoUrl = u; }
    public CompanySize getCompanySize()                  { return companySize; }
    public void setCompanySize(final CompanySize s)      { this.companySize = s; }
    public String getIndustry()                          { return industry; }
    public void setIndustry(final String i)              { this.industry = i; }
    public String getWebsite()                           { return website; }
    public void setWebsite(final String w)               { this.website = w; }
    public String getDescription()                       { return description; }
    public void setDescription(final String d)           { this.description = d; }
    public String getGstNumber()                         { return gstNumber; }
    public void setGstNumber(final String g)             { this.gstNumber = g; }
    public boolean isVerified()                          { return verified; }
    public void setVerified(final boolean v)             { this.verified = v; }
    public List<Map<String, Object>> getVerificationDocuments() { return verificationDocuments; }
    public void setVerificationDocuments(final List<Map<String, Object>> docs) { this.verificationDocuments = docs; }
    public Point getPrimaryLocation()                    { return primaryLocation; }
    public void setPrimaryLocation(final Point p)        { this.primaryLocation = p; }
    public String getAddress()                           { return address; }
    public void setAddress(final String a)               { this.address = a; }
    public String getCity()                              { return city; }
    public void setCity(final String c)                  { this.city = c; }
    public String getState()                             { return state; }
    public void setState(final String s)                 { this.state = s; }
    public String getCountry()                           { return country; }
    public void setCountry(final String c)               { this.country = c; }
    public String getPincode()                           { return pincode; }
    public void setPincode(final String p)               { this.pincode = p; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof EmployerProfile other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
