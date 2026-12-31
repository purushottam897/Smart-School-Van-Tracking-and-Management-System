package com.schoolvan.tracking.service;

import com.schoolvan.tracking.config.FirebaseConfig;
import com.schoolvan.tracking.dto.AdminDtos.*;
import com.schoolvan.tracking.dto.RouteDtos.GeocodeResult;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private static final String TEMP_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789@#!";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final ParentRepository parentRepository;
    private final StudentRepository studentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final VanRepository vanRepository;
    private final RouteRepository routeRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final RideRepository rideRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final StudentCodeService studentCodeService;
    private final GoogleMapsService googleMapsService;
    private final FirebaseConfig firebaseConfig;
    private final AuditService auditService;

    public AdminService(
            UserRepository userRepository,
            DriverRepository driverRepository,
            ParentRepository parentRepository,
            StudentRepository studentRepository,
            ParentStudentRepository parentStudentRepository,
            VanRepository vanRepository,
            RouteRepository routeRepository,
            StudentRouteRepository studentRouteRepository,
            RideRepository rideRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            StudentCodeService studentCodeService,
            GoogleMapsService googleMapsService,
            FirebaseConfig firebaseConfig,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
        this.parentRepository = parentRepository;
        this.studentRepository = studentRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.vanRepository = vanRepository;
        this.routeRepository = routeRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.rideRepository = rideRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.studentCodeService = studentCodeService;
        this.googleMapsService = googleMapsService;
        this.firebaseConfig = firebaseConfig;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        return new AdminDashboardResponse(
                studentRepository.countByActiveTrue(),
                driverRepository.countByActiveTrue(),
                parentRepository.countByVerifiedTrue(),
                vanRepository.countByActiveTrue(),
                routeRepository.countByActiveTrue(),
                rideRepository.countByStatus(RideStatus.ACTIVE),
                googleMapsService.isConfigured(),
                firebaseConfig.isInitialized()
        );
    }

    // ---------- Drivers ----------
    @Transactional
    public DriverResponse createDriver(CreateDriverRequest req, Long adminUserId, String ip) {
        String email = req.email().trim().toLowerCase();
        String mobile = req.mobileNumber().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered.");
        }
        if (userRepository.existsByMobileNumber(mobile)) {
            throw new ApiException(HttpStatus.CONFLICT, "Mobile number is already registered.");
        }
        if (req.licenseNumber() != null && !req.licenseNumber().isBlank()
                && driverRepository.existsByLicenseNumber(req.licenseNumber().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "License number is already registered.");
        }

        String tempPassword = (req.initialPassword() == null || req.initialPassword().isBlank())
                ? generateTempPassword() : req.initialPassword();
        boolean generated = req.initialPassword() == null || req.initialPassword().isBlank();

        User admin = userRepository.findById(adminUserId).orElse(null);

        User user = new User();
        user.setEmail(email);
        user.setMobileNumber(mobile);
        user.setFullName(req.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(tempPassword));
        user.setRole(Role.DRIVER);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordChangedAt(Instant.now());
        user = userRepository.save(user);

        Driver driver = new Driver();
        driver.setUser(user);
        driver.setAddress(req.address().trim());
        driver.setLicenseNumber(blankToNull(req.licenseNumber()));
        driver.setLicenseExpiryDate(req.licenseExpiryDate());
        driver.setExperienceYears(req.experienceYears() == null ? BigDecimal.ZERO : req.experienceYears());
        driver.setProfilePhotoUrl(blankToNull(req.profilePhotoUrl()));
        driver.setPublicContactApproved(req.publicContactApproved());
        driver.setActive(true);
        driver.setCreatedByAdmin(admin);
        driver = driverRepository.save(driver);

        auditService.record(admin, "DRIVER_CREATED", "DRIVER", driver.getId(),
                "Created driver account for " + user.getFullName() + " (" + email + ")", ip);

        return toDriverResponse(driver, null, generated ? tempPassword : null);
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> listDrivers() {
        Map<Long, Van> vanByDriver = vanRepository.findAllWithDriver().stream()
                .filter(v -> v.getAssignedDriver() != null)
                .collect(Collectors.toMap(v -> v.getAssignedDriver().getId(), v -> v, (a, b) -> a));
        return driverRepository.findAllWithUser().stream()
                .map(d -> toDriverResponse(d, vanByDriver.get(d.getId()), null))
                .toList();
    }

    @Transactional
    public DriverResponse updateDriver(Long driverId, UpdateDriverRequest req, Long adminUserId, String ip) {
        Driver d = driverRepository.findById(driverId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Driver not found"));
        User u = d.getUser();
        String mobile = req.mobileNumber().trim();
        if (!mobile.equals(u.getMobileNumber()) && userRepository.existsByMobileNumber(mobile)) {
            throw new ApiException(HttpStatus.CONFLICT, "Mobile number is already in use.");
        }
        String license = blankToNull(req.licenseNumber());
        if (license != null && !license.equals(d.getLicenseNumber()) && driverRepository.existsByLicenseNumber(license)) {
            throw new ApiException(HttpStatus.CONFLICT, "License number is already registered.");
        }
        u.setFullName(req.fullName().trim());
        u.setMobileNumber(mobile);
        userRepository.save(u);

        d.setAddress(req.address().trim());
        d.setLicenseNumber(license);
        d.setLicenseExpiryDate(req.licenseExpiryDate());
        d.setExperienceYears(req.experienceYears() == null ? BigDecimal.ZERO : req.experienceYears());
        d.setProfilePhotoUrl(blankToNull(req.profilePhotoUrl()));
        d.setPublicContactApproved(req.publicContactApproved());
        driverRepository.save(d);

        auditService.record(adminUserId, "DRIVER_UPDATED", "DRIVER", d.getId(),
                "Updated driver profile for " + u.getFullName(), ip);
        Van assigned = vanRepository.findByAssignedDriverId(d.getId()).orElse(null);
        return toDriverResponse(d, assigned, null);
    }

    @Transactional
    public DriverResponse toggleDriverStatus(Long driverId, boolean active, Long adminUserId, String ip) {
        Driver d = driverRepository.findById(driverId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Driver not found"));
        d.setActive(active);
        d.getUser().setStatus(active ? UserStatus.ACTIVE : UserStatus.INACTIVE);
        userRepository.save(d.getUser());
        driverRepository.save(d);

        auditService.record(adminUserId, active ? "DRIVER_ACTIVATED" : "DRIVER_DEACTIVATED", "DRIVER", d.getId(),
                (active ? "Activated" : "Deactivated") + " driver " + d.getUser().getFullName(), ip);
        Van assigned = vanRepository.findByAssignedDriverId(d.getId()).orElse(null);
        return toDriverResponse(d, assigned, null);
    }

    @Transactional
    public void resetDriverPassword(Long driverId, String newPassword, Long adminUserId, String ip) {
        Driver d = driverRepository.findById(driverId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Driver not found"));
        User u = d.getUser();
        u.setPasswordHash(passwordEncoder.encode(newPassword));
        u.setPasswordChangedAt(Instant.now());
        u.setFailedLoginAttempts(0);
        u.setLockedUntil(null);
        if (u.getStatus() == UserStatus.LOCKED) {
            u.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(u);
        auditService.record(adminUserId, "DRIVER_PASSWORD_RESET", "DRIVER", d.getId(),
                "Admin reset password for driver " + u.getFullName(), ip);
    }

    // ---------- Students ----------
    @Transactional
    public StudentResponse createStudent(CreateStudentRequest req, Long adminUserId, String ip) {
        String admNo = blankToNull(req.admissionNumber());
        if (admNo != null && studentRepository.existsByAdmissionNumber(admNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Admission number already exists.");
        }
        Student s = new Student();
        s.setStudentCode(studentCodeService.nextStudentCode());
        s.setFullName(req.fullName().trim());
        s.setClassName(req.className().trim());
        s.setSection(req.section().trim());
        s.setAdmissionNumber(admNo);
        s.setAdmissionDate(req.admissionDate());
        s.setDateOfBirth(req.dateOfBirth());
        s.setPickupAddress(req.pickupAddress().trim());
        s.setPickupLat(req.pickupLat());
        s.setPickupLng(req.pickupLng());
        s.setDropoffAddress(req.dropoffAddress().trim());
        s.setDropoffLat(req.dropoffLat());
        s.setDropoffLng(req.dropoffLng());
        s.setExpectedParentName(blankToNull(req.expectedParentName()));
        s.setExpectedParentEmail(lowerOrNull(req.expectedParentEmail()));
        s.setExpectedParentMobile(blankToNull(req.expectedParentMobile()));
        s.setSecondaryParentEmail(lowerOrNull(req.secondaryParentEmail()));
        s.setSecondaryParentMobile(blankToNull(req.secondaryParentMobile()));
        s.setActive(true);
        s.setCreatedByAdmin(userRepository.findById(adminUserId).orElse(null));

        applyGeocodeIfPossible(s);
        s = studentRepository.save(s);

        auditService.record(adminUserId, "STUDENT_CREATED", "STUDENT", s.getId(),
                "Created student " + s.getFullName() + " (" + s.getStudentCode() + ")", ip);
        return toStudentResponse(s, null);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents() {
        Map<Long, StudentRoute> routeByStudent = new HashMap<>();
        for (StudentRoute sr : studentRouteRepository.findAllActive()) {
            routeByStudent.putIfAbsent(sr.getStudent().getId(), sr);
        }
        return studentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(s -> toStudentResponse(s, routeByStudent.get(s.getId())))
                .toList();
    }

    @Transactional
    public StudentResponse updateStudent(Long studentId, UpdateStudentRequest req, Long adminUserId, String ip) {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        String admNo = blankToNull(req.admissionNumber());
        if (admNo != null && !admNo.equals(s.getAdmissionNumber()) && studentRepository.existsByAdmissionNumber(admNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Admission number already exists.");
        }
        s.setFullName(req.fullName().trim());
        s.setClassName(req.className().trim());
        s.setSection(req.section().trim());
        s.setAdmissionNumber(admNo);
        s.setAdmissionDate(req.admissionDate());
        s.setDateOfBirth(req.dateOfBirth());
        s.setPickupAddress(req.pickupAddress().trim());
        s.setPickupLat(req.pickupLat());
        s.setPickupLng(req.pickupLng());
        s.setDropoffAddress(req.dropoffAddress().trim());
        s.setDropoffLat(req.dropoffLat());
        s.setDropoffLng(req.dropoffLng());
        s.setExpectedParentName(blankToNull(req.expectedParentName()));
        s.setExpectedParentEmail(lowerOrNull(req.expectedParentEmail()));
        s.setExpectedParentMobile(blankToNull(req.expectedParentMobile()));
        s.setSecondaryParentEmail(lowerOrNull(req.secondaryParentEmail()));
        s.setSecondaryParentMobile(blankToNull(req.secondaryParentMobile()));
        if (req.active() != null) {
            s.setActive(req.active());
        }
        applyGeocodeIfPossible(s);
        s = studentRepository.save(s);

        auditService.record(adminUserId, "STUDENT_UPDATED", "STUDENT", s.getId(),
                "Updated student " + s.getStudentCode(), ip);
        StudentRoute sr = studentRouteRepository.findActiveByStudentId(s.getId()).stream().findFirst().orElse(null);
        return toStudentResponse(s, sr);
    }

    @Transactional
    public StudentResponse geocodeStudent(Long studentId, Long adminUserId, String ip) {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        GeocodeResult pickup = googleMapsService.geocodeAddress(s.getPickupAddress());
        s.setPickupLat(pickup.latitude());
        s.setPickupLng(pickup.longitude());
        if (s.getDropoffAddress() != null && !s.getDropoffAddress().isBlank()) {
            GeocodeResult dropoff = googleMapsService.geocodeAddress(s.getDropoffAddress());
            s.setDropoffLat(dropoff.latitude());
            s.setDropoffLng(dropoff.longitude());
        }
        s.setGeocodeStatus(GeocodeStatus.GEOCODED);
        studentRepository.save(s);
        auditService.record(adminUserId, "STUDENT_GEOCODED", "STUDENT", s.getId(),
                "Geocoded pickup/dropoff for student " + s.getStudentCode(), ip);
        StudentRoute sr = studentRouteRepository.findActiveByStudentId(s.getId()).stream().findFirst().orElse(null);
        return toStudentResponse(s, sr);
    }

    // ---------- Parents ----------
    @Transactional(readOnly = true)
    public List<ParentResponse> listParents() {
        List<Parent> parents = parentRepository.findAllWithUser();
        Map<Long, List<LinkedChildBrief>> childrenByParent = new HashMap<>();
        for (ParentStudent ps : parentStudentRepository.findAllActiveWithDetails()) {
            childrenByParent.computeIfAbsent(ps.getParent().getId(), k -> new ArrayList<>())
                    .add(new LinkedChildBrief(
                            ps.getId(),
                            ps.getStudent().getId(),
                            ps.getStudent().getStudentCode(),
                            ps.getStudent().getFullName(),
                            ps.getStudent().getClassName(),
                            ps.getStudent().getSection(),
                            ps.getRelationshipType(),
                            ps.isPrimary(),
                            ps.getLinkedVia(),
                            ps.getStatus()
                    ));
        }
        return parents.stream().map(p -> new ParentResponse(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getEmail(),
                p.getUser().getMobileNumber(),
                p.getAddress(),
                p.isVerified(),
                p.isNotificationsEnabled(),
                p.getFcmToken() != null && !p.getFcmToken().isBlank(),
                p.getUser().getStatus(),
                childrenByParent.getOrDefault(p.getId(), List.of()),
                p.getCreatedAt()
        )).toList();
    }

    @Transactional
    public void linkParentToStudent(ParentLinkChildRequest req, Long adminUserId, String ip) {
        Parent parent = parentRepository.findById(req.parentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent not found"));
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        User admin = userRepository.findById(adminUserId).orElse(null);

        Optional<ParentStudent> existing = parentStudentRepository.findByParentIdAndStudentId(parent.getId(), student.getId());
        if (existing.isPresent() && existing.get().getStatus() == LinkStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Parent is already linked to this student.");
        }
        long activeCount = parentStudentRepository.countByStudentIdAndStatus(student.getId(), LinkStatus.ACTIVE);
        if (activeCount >= 2) {
            throw new ApiException(HttpStatus.CONFLICT, "A student can have at most two active parent accounts.");
        }

        ParentStudent link = existing.orElseGet(ParentStudent::new);
        link.setParent(parent);
        link.setStudent(student);
        link.setRelationshipType(req.relationshipType() == null ? RelationshipType.GUARDIAN : req.relationshipType());
        link.setPrimary(req.primary() || activeCount == 0);
        link.setStatus(LinkStatus.ACTIVE);
        link.setLinkedVia(LinkedVia.ADMIN_LINKED);
        link.setLinkedByAdmin(admin);
        link.setRevokedAt(null);
        parentStudentRepository.save(link);

        auditService.record(admin, "PARENT_STUDENT_LINKED", "PARENT_STUDENT", student.getId(),
                "Linked parent " + parent.getUser().getEmail() + " to student " + student.getStudentCode(), ip);
    }

    @Transactional
    public void revokeParentStudentLink(Long linkId, Long adminUserId, String ip) {
        ParentStudent link = parentStudentRepository.findById(linkId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent-student link not found"));
        link.setStatus(LinkStatus.REVOKED);
        link.setRevokedAt(Instant.now());
        parentStudentRepository.save(link);

        auditService.record(adminUserId, "PARENT_STUDENT_REVOKED", "PARENT_STUDENT", link.getId(),
                "Revoked parent link for student " + link.getStudent().getStudentCode(), ip);
    }

    // ---------- Vans ----------
    @Transactional(readOnly = true)
    public List<VanResponse> listVans() {
        return vanRepository.findAllWithDriver().stream().map(this::toVanResponse).toList();
    }

    @Transactional
    public VanResponse createVan(VanRequest req, Long adminUserId, String ip) {
        if (vanRepository.existsByRegistrationNumberIgnoreCase(req.registrationNumber().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Van registration number already exists.");
        }
        Van van = new Van();
        applyVanFields(van, req);
        van = vanRepository.save(van);
        auditService.record(adminUserId, "VAN_CREATED", "VAN", van.getId(),
                "Registered van " + van.getRegistrationNumber(), ip);
        return toVanResponse(van);
    }

    @Transactional
    public VanResponse updateVan(Long vanId, VanRequest req, Long adminUserId, String ip) {
        Van van = vanRepository.findById(vanId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Van not found"));
        String reg = req.registrationNumber().trim();
        if (!reg.equalsIgnoreCase(van.getRegistrationNumber()) && vanRepository.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new ApiException(HttpStatus.CONFLICT, "Van registration number already exists.");
        }
        applyVanFields(van, req);
        van = vanRepository.save(van);
        auditService.record(adminUserId, "VAN_UPDATED", "VAN", van.getId(),
                "Updated van " + van.getRegistrationNumber(), ip);
        return toVanResponse(van);
    }

    private void applyVanFields(Van van, VanRequest req) {
        van.setRegistrationNumber(req.registrationNumber().trim().toUpperCase());
        van.setModel(req.model().trim());
        van.setManufacturer(blankToNull(req.manufacturer()));
        van.setCapacity(req.capacity());
        if (req.active() != null) {
            van.setActive(req.active());
        }
        van.setNotes(blankToNull(req.notes()));
        if (req.assignedDriverId() != null) {
            Driver driver = driverRepository.findById(req.assignedDriverId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Driver not found"));
            // Release driver from previous van to satisfy unique uk_vans_driver
            vanRepository.findByAssignedDriverId(driver.getId()).ifPresent(other -> {
                if (van.getId() == null || !other.getId().equals(van.getId())) {
                    other.setAssignedDriver(null);
                    vanRepository.saveAndFlush(other);
                }
            });
            van.setAssignedDriver(driver);
        } else {
            van.setAssignedDriver(null);
        }
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listAuditLogs() {
        return auditLogRepository.findRecentWithActor().stream().limit(150).map(a -> new AuditLogResponse(
                a.getId(),
                a.getActorUser() == null ? "System" : a.getActorUser().getFullName(),
                a.getActorRole(),
                a.getAction(),
                a.getEntityType(),
                a.getEntityId(),
                a.getSummary(),
                a.getIpAddress(),
                a.getCreatedAt()
        )).toList();
    }

    private void applyGeocodeIfPossible(Student s) {
        if (s.getPickupLat() != null && s.getPickupLng() != null) {
            s.setGeocodeStatus(GeocodeStatus.GEOCODED);
            return;
        }
        if (googleMapsService.isConfigured()) {
            try {
                GeocodeResult res = googleMapsService.geocodeAddress(s.getPickupAddress());
                s.setPickupLat(res.latitude());
                s.setPickupLng(res.longitude());
                s.setGeocodeStatus(GeocodeStatus.GEOCODED);
                return;
            } catch (Exception ex) {
                s.setGeocodeStatus(GeocodeStatus.FAILED);
                return;
            }
        }
        s.setGeocodeStatus(GeocodeStatus.PENDING);
    }

    private String generateTempPassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(TEMP_CHARS.charAt(RANDOM.nextInt(TEMP_CHARS.length())));
        }
        return sb.toString();
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private static String lowerOrNull(String v) {
        return v == null || v.isBlank() ? null : v.trim().toLowerCase();
    }

    private DriverResponse toDriverResponse(Driver d, Van van, String tempPassword) {
        return new DriverResponse(
                d.getId(), d.getUser().getId(), d.getUser().getFullName(), d.getUser().getEmail(),
                d.getUser().getMobileNumber(), d.getAddress(), d.getLicenseNumber(), d.getLicenseExpiryDate(),
                d.getExperienceYears(), d.getProfilePhotoUrl(), d.isPublicContactApproved(),
                d.getAverageRating(), d.getRatingCount(), d.isActive(), d.getUser().getStatus(),
                van == null ? null : van.getId(), van == null ? null : van.getRegistrationNumber(),
                tempPassword, d.getCreatedAt()
        );
    }

    private StudentResponse toStudentResponse(Student s, StudentRoute sr) {
        Route r = sr == null ? null : sr.getRoute();
        return new StudentResponse(
                s.getId(), s.getStudentCode(), s.getFullName(), s.getClassName(), s.getSection(),
                s.getAdmissionNumber(), s.getAdmissionDate(), s.getDateOfBirth(),
                s.getPickupAddress(), s.getPickupLat(), s.getPickupLng(),
                s.getDropoffAddress(), s.getDropoffLat(), s.getDropoffLng(),
                s.getGeocodeStatus(), s.getExpectedParentName(), s.getExpectedParentEmail(),
                s.getExpectedParentMobile(), s.getSecondaryParentEmail(), s.getSecondaryParentMobile(),
                s.isActive(),
                r == null ? null : r.getId(),
                r == null ? null : r.getName(),
                r == null || r.getVan() == null ? null : r.getVan().getRegistrationNumber(),
                r == null || r.getDriver() == null ? null : r.getDriver().getUser().getFullName(),
                s.getCreatedAt()
        );
    }

    private VanResponse toVanResponse(Van v) {
        return new VanResponse(
                v.getId(), v.getRegistrationNumber(), v.getModel(), v.getManufacturer(), v.getCapacity(),
                v.getAssignedDriver() == null ? null : v.getAssignedDriver().getId(),
                v.getAssignedDriver() == null ? null : v.getAssignedDriver().getUser().getFullName(),
                v.isActive(), v.getNotes(), v.getCreatedAt()
        );
    }
}
