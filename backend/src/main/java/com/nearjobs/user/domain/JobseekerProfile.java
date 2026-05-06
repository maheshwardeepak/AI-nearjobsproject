package com.nearjobs.user.domain;

import com.nearjobs.common.audit.Auditable;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Jobseeker-specific profile. One-to-one with {@link User}; created lazily
 * the first time a jobseeker fills out their profile.
 */
@Entity
@Table(name = "jobseeker_profiles", indexes = {
        @Index(name = "idx_jobseeker_city_e", columnList = "city")
})
public class JobseekerProfile extends Auditable {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 160)
    private String headline;

    @Column(columnDefinition = "text")
    private String bio;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> skills = new ArrayList<>();

    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;

    @Column(name = "current_location", columnDefinition = "geography(Point,4326)")
    private Point currentLocation;

    @Column(length = 500) private String address;
    @Column(length = 120) private String city;
    @Column(length = 120) private String state;
    @Column(length = 120) private String country;
    @Column(length = 20)  private String pincode;

    @Column(name = "preferred_radius_km", nullable = false)
    private int preferredRadiusKm = 10;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "preferred_job_types", columnDefinition = "text[]")
    private List<String> preferredJobTypes = new ArrayList<>();

    @Column(name = "expected_salary_min", precision = 12, scale = 2)
    private BigDecimal expectedSalaryMin;

    @Column(name = "expected_salary_max", precision = 12, scale = 2)
    private BigDecimal expectedSalaryMax;

    @Column(name = "resume_url", length = 500)
    private String resumeUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Availability availability = Availability.FLEXIBLE;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> languages = new ArrayList<>(List.of("en"));

    // ---- getters / setters ----
    public UUID getId()                       { return id; }
    public void setId(final UUID id)          { this.id = id; }
    public User getUser()                     { return user; }
    public void setUser(final User user)      { this.user = user; }
    public String getHeadline()               { return headline; }
    public void setHeadline(final String h)   { this.headline = h; }
    public String getBio()                    { return bio; }
    public void setBio(final String bio)      { this.bio = bio; }
    public List<String> getSkills()           { return skills; }
    public void setSkills(final List<String> s) { this.skills = s; }
    public int getExperienceYears()           { return experienceYears; }
    public void setExperienceYears(final int y){ this.experienceYears = y; }
    public Point getCurrentLocation()         { return currentLocation; }
    public void setCurrentLocation(final Point p) { this.currentLocation = p; }
    public String getAddress()                { return address; }
    public void setAddress(final String a)    { this.address = a; }
    public String getCity()                   { return city; }
    public void setCity(final String c)       { this.city = c; }
    public String getState()                  { return state; }
    public void setState(final String s)      { this.state = s; }
    public String getCountry()                { return country; }
    public void setCountry(final String c)    { this.country = c; }
    public String getPincode()                { return pincode; }
    public void setPincode(final String p)    { this.pincode = p; }
    public int getPreferredRadiusKm()         { return preferredRadiusKm; }
    public void setPreferredRadiusKm(final int r) { this.preferredRadiusKm = r; }
    public List<String> getPreferredJobTypes(){ return preferredJobTypes; }
    public void setPreferredJobTypes(final List<String> j) { this.preferredJobTypes = j; }
    public BigDecimal getExpectedSalaryMin()  { return expectedSalaryMin; }
    public void setExpectedSalaryMin(final BigDecimal s) { this.expectedSalaryMin = s; }
    public BigDecimal getExpectedSalaryMax()  { return expectedSalaryMax; }
    public void setExpectedSalaryMax(final BigDecimal s) { this.expectedSalaryMax = s; }
    public String getResumeUrl()              { return resumeUrl; }
    public void setResumeUrl(final String r)  { this.resumeUrl = r; }
    public Availability getAvailability()     { return availability; }
    public void setAvailability(final Availability a) { this.availability = a; }
    public List<String> getLanguages()        { return languages; }
    public void setLanguages(final List<String> l) { this.languages = l; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof JobseekerProfile other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
