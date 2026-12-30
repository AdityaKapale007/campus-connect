package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.dto.common.PageResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AuditLogService;
import com.campusconnect.service.FileStorageService;
import com.campusconnect.service.NotificationService;
import com.campusconnect.service.QrCodeService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/campus")
public class CampusController {

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementReadRepository annReadRepository;
    private final DepartmentRepository departmentRepository;
    private final ClassGroupRepository classGroupRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegRepository;
    private final CampusLocationRepository locationRepository;
    private final ClubRepository clubRepository;
    private final ClubMembershipRepository clubMembershipRepository;
    private final SportsTeamRepository sportsTeamRepository;
    private final BookRepository bookRepository;
    private final BookIssueRepository bookIssueRepository;
    private final PlacementOpportunityRepository placementRepository;
    private final JobApplicationRepository jobAppRepository;
    private final FileStorageService fileStorageService;
    private final QrCodeService qrCodeService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public CampusController(AnnouncementRepository announcementRepository, AnnouncementReadRepository annReadRepository,
                            DepartmentRepository departmentRepository, ClassGroupRepository classGroupRepository,
                            UserRepository userRepository, StudentRepository studentRepository,
                            EventRepository eventRepository, EventRegistrationRepository eventRegRepository,
                            CampusLocationRepository locationRepository, ClubRepository clubRepository,
                            ClubMembershipRepository clubMembershipRepository, SportsTeamRepository sportsTeamRepository,
                            BookRepository bookRepository, BookIssueRepository bookIssueRepository,
                            PlacementOpportunityRepository placementRepository, JobApplicationRepository jobAppRepository,
                            FileStorageService fileStorageService, QrCodeService qrCodeService,
                            NotificationService notificationService, AuditLogService auditLogService) {
        this.announcementRepository = announcementRepository;
        this.annReadRepository = annReadRepository;
        this.departmentRepository = departmentRepository;
        this.classGroupRepository = classGroupRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.eventRepository = eventRepository;
        this.eventRegRepository = eventRegRepository;
        this.locationRepository = locationRepository;
        this.clubRepository = clubRepository;
        this.clubMembershipRepository = clubMembershipRepository;
        this.sportsTeamRepository = sportsTeamRepository;
        this.bookRepository = bookRepository;
        this.bookIssueRepository = bookIssueRepository;
        this.placementRepository = placementRepository;
        this.jobAppRepository = jobAppRepository;
        this.fileStorageService = fileStorageService;
        this.qrCodeService = qrCodeService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    // ---------- ANNOUNCEMENTS ----------
    @GetMapping("/announcements")
    public ApiResponse<PageResponse<Map<String, Object>>> listAnnouncements(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        AnnouncementCategory cat = (category == null || category.isBlank()) ? null : AnnouncementCategory.valueOf(category.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        Long uid = SecurityUtils.currentUserId();
        Set<Long> readIds = new HashSet<>();
        annReadRepository.findByUserId(uid).forEach(r -> readIds.add(r.getAnnouncement().getId()));
        return ApiResponse.ok(PageResponse.from(
                announcementRepository.search(cat, deptId, cleanQ, PageRequest.of(page, size)),
                a -> DtoMapper.announcement(a, readIds.contains(a.getId()))));
    }

    @PostMapping(value = "/announcements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createAnnouncement(
            @RequestParam String title, @RequestParam String content,
            @RequestParam(defaultValue = "GENERAL") String category,
            @RequestParam(defaultValue = "NORMAL") String priority,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long classId,
            @RequestParam(defaultValue = "false") boolean pinned,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        User author = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        Announcement a = new Announcement();
        a.setTitle(title.trim());
        a.setContent(content.trim());
        a.setCategory(AnnouncementCategory.valueOf(category.toUpperCase()));
        a.setPriority(priority.toUpperCase());
        a.setAuthor(author);
        a.setPinned(pinned && SecurityUtils.isAdmin());
        if (departmentId != null) a.setDepartment(departmentRepository.findById(departmentId).orElse(null));
        if (classId != null) a.setClassGroup(classGroupRepository.findById(classId).orElse(null));
        if (file != null && !file.isEmpty()) {
            var sf = fileStorageService.store(file, "announcements", FileStorageService.DOCUMENT_EXTENSIONS);
            a.setAttachmentOriginalName(sf.originalName());
            a.setAttachmentStoredName(sf.storedPath());
        }
        a = announcementRepository.save(a);
        notificationService.notifyAllActive("New Notice: " + a.getTitle(), a.getCategory().name() + " announcement published.",
                NotificationType.ANNOUNCEMENT, "announcements");
        auditLogService.log("CREATE_ANNOUNCEMENT", "Announcement", a.getId(), a.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Announcement published", DtoMapper.announcement(a, true)));
    }

    @PostMapping("/announcements/{id}/read")
    public ApiResponse<Void> markAnnouncementRead(@PathVariable Long id) {
        Long uid = SecurityUtils.currentUserId();
        if (!annReadRepository.existsByAnnouncementIdAndUserId(id, uid)) {
            AnnouncementRead ar = new AnnouncementRead();
            ar.setAnnouncement(announcementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Announcement", id)));
            ar.setUser(userRepository.findById(uid).orElseThrow());
            annReadRepository.save(ar);
        }
        return ApiResponse.message("Marked as read");
    }

    @GetMapping("/announcements/{id}/attachment")
    public ResponseEntity<Resource> downloadAnnAttachment(@PathVariable Long id) {
        Announcement a = announcementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Announcement", id));
        Resource res = fileStorageService.loadAsResource(a.getAttachmentStoredName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeFor(a.getAttachmentStoredName())))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.getAttachmentOriginalName() + "\"")
                .body(res);
    }

    @PutMapping("/announcements/{id}")
    @PreAuthorize("hasAnyRole('FACULTY','ADMIN')")
    public ApiResponse<Map<String, Object>> updateAnnouncement(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Announcement a = announcementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Announcement", id));
        if (body.get("title") != null && !String.valueOf(body.get("title")).isBlank()) a.setTitle(String.valueOf(body.get("title")).trim());
        if (body.get("content") != null && !String.valueOf(body.get("content")).isBlank()) a.setContent(String.valueOf(body.get("content")).trim());
        if (body.get("category") != null) a.setCategory(AnnouncementCategory.valueOf(String.valueOf(body.get("category")).toUpperCase()));
        if (body.get("priority") != null) a.setPriority(String.valueOf(body.get("priority")).toUpperCase());
        if (body.containsKey("pinned") && SecurityUtils.isAdmin()) a.setPinned(Boolean.parseBoolean(String.valueOf(body.get("pinned"))));
        a = announcementRepository.save(a);
        auditLogService.log("UPDATE_ANNOUNCEMENT", "Announcement", a.getId(), a.getTitle());
        return ApiResponse.ok("Announcement updated", DtoMapper.announcement(a, true));
    }

    @DeleteMapping("/announcements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementRepository.deleteById(id);
        return ApiResponse.message("Announcement deleted");
    }

    // ---------- EVENTS & QR CHECK-IN ----------
    @GetMapping("/events")
    public ApiResponse<PageResponse<Map<String, Object>>> listEvents(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        EventCategory cat = (category == null || category.isBlank()) ? null : EventCategory.valueOf(category.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        Long uid = SecurityUtils.currentUserId();
        Map<Long, EventRegistration> myRegs = new HashMap<>();
        eventRegRepository.findByUserIdOrderByCreatedAtDesc(uid).forEach(r -> myRegs.put(r.getEvent().getId(), r));
        return ApiResponse.ok(PageResponse.from(
                eventRepository.search(cat, cleanQ, PageRequest.of(page, size)),
                e -> DtoMapper.event(e, eventRegRepository.countByEventId(e.getId()), myRegs.containsKey(e.getId()), myRegs.get(e.getId()))));
    }

    @GetMapping("/events/my-registrations")
    public ApiResponse<List<Map<String, Object>>> myEventRegs() {
        Long uid = SecurityUtils.currentUserId();
        return ApiResponse.ok(eventRegRepository.findByUserIdOrderByCreatedAtDesc(uid).stream().map(r -> {
            Map<String, Object> m = DtoMapper.event(r.getEvent(), eventRegRepository.countByEventId(r.getEvent().getId()), true, r);
            m.put("teamName", r.getTeamName());
            m.put("teamMembers", r.getTeamMembers());
            return m;
        }).toList());
    }

    @PostMapping("/events")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createEvent(@RequestBody Map<String, Object> body) {
        User creator = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        Event e = new Event();
        e.setTitle(String.valueOf(body.get("title")).trim());
        e.setDescription(String.valueOf(body.get("description")).trim());
        e.setCategory(EventCategory.valueOf(String.valueOf(body.getOrDefault("category", "OTHER")).toUpperCase()));
        e.setVenue(String.valueOf(body.get("venue")).trim());
        String dt = String.valueOf(body.get("eventDate"));
        e.setEventDate(LocalDateTime.parse(dt.length() == 16 ? dt + ":00" : dt));
        if (body.get("registrationDeadline") != null && !String.valueOf(body.get("registrationDeadline")).isBlank()) {
            String rd = String.valueOf(body.get("registrationDeadline"));
            e.setRegistrationDeadline(LocalDateTime.parse(rd.length() == 16 ? rd + ":00" : rd));
        }
        if (body.get("maxParticipants") != null && !String.valueOf(body.get("maxParticipants")).isBlank()) {
            e.setMaxParticipants(Integer.parseInt(String.valueOf(body.get("maxParticipants"))));
        }
        e.setTeamEvent(Boolean.parseBoolean(String.valueOf(body.getOrDefault("teamEvent", false))));
        e.setOrganizer(body.get("organizer") == null ? "CampusConnect" : String.valueOf(body.get("organizer")));
        e.setCreatedBy(creator);
        e = eventRepository.save(e);
        auditLogService.log("CREATE_EVENT", "Event", e.getId(), e.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Event created", DtoMapper.event(e, 0, false, null)));
    }

    @PutMapping("/events/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ApiResponse<Map<String, Object>> updateEvent(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Event e = eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event", id));
        if (body.get("title") != null && !String.valueOf(body.get("title")).isBlank()) e.setTitle(String.valueOf(body.get("title")).trim());
        if (body.get("description") != null && !String.valueOf(body.get("description")).isBlank()) e.setDescription(String.valueOf(body.get("description")).trim());
        if (body.get("category") != null) e.setCategory(EventCategory.valueOf(String.valueOf(body.get("category")).toUpperCase()));
        if (body.get("venue") != null && !String.valueOf(body.get("venue")).isBlank()) e.setVenue(String.valueOf(body.get("venue")).trim());
        if (body.get("eventDate") != null && !String.valueOf(body.get("eventDate")).isBlank()) {
            String dt = String.valueOf(body.get("eventDate"));
            e.setEventDate(LocalDateTime.parse(dt.length() == 16 ? dt + ":00" : dt));
        }
        if (body.containsKey("maxParticipants") && body.get("maxParticipants") != null && !String.valueOf(body.get("maxParticipants")).isBlank()) {
            e.setMaxParticipants(Integer.parseInt(String.valueOf(body.get("maxParticipants"))));
        }
        if (body.containsKey("teamEvent")) e.setTeamEvent(Boolean.parseBoolean(String.valueOf(body.get("teamEvent"))));
        if (body.containsKey("organizer") && body.get("organizer") != null) e.setOrganizer(String.valueOf(body.get("organizer")));
        e = eventRepository.save(e);
        auditLogService.log("UPDATE_EVENT", "Event", e.getId(), e.getTitle());
        return ApiResponse.ok("Event updated", DtoMapper.event(e, eventRegRepository.countByEventId(id), false, null));
    }

    @DeleteMapping("/events/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteEvent(@PathVariable Long id) {
        eventRepository.deleteById(id);
        auditLogService.log("DELETE_EVENT", "Event", id, "Deleted event");
        return ApiResponse.message("Event deleted");
    }

    @PostMapping("/events/{id}/register")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> registerEvent(@PathVariable Long id,
                                                                           @RequestBody(required = false) Map<String, String> body) {
        Event e = eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event", id));
        Long uid = SecurityUtils.currentUserId();
        if (eventRegRepository.findByEventIdAndUserId(id, uid).isPresent()) {
            throw new ConflictException("You are already registered for this event");
        }
        if (e.getRegistrationDeadline() != null && LocalDateTime.now().isAfter(e.getRegistrationDeadline())) {
            throw new BadRequestException("Registration deadline has passed");
        }
        long count = eventRegRepository.countByEventId(id);
        if (e.getMaxParticipants() != null && count >= e.getMaxParticipants()) {
            throw new BadRequestException("Event registration is full");
        }
        EventRegistration reg = new EventRegistration();
        reg.setEvent(e);
        reg.setUser(userRepository.findById(uid).orElseThrow());
        if (body != null) {
            reg.setTeamName(body.get("teamName"));
            reg.setTeamMembers(body.get("teamMembers"));
        }
        reg.setQrCodeToken("CC-EVT-" + id + "-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        reg = eventRegRepository.save(reg);
        notificationService.notifyUser(reg.getUser(), "Event Registered: " + e.getTitle(),
                "Venue: " + e.getVenue() + " on " + e.getEventDate().toLocalDate() + ". Your QR pass is ready.",
                NotificationType.EVENT, "events");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Registered successfully", DtoMapper.event(e, count + 1, true, reg)));
    }

    @GetMapping(value = "/events/registrations/{regId}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> registrationQr(@PathVariable Long regId) {
        EventRegistration reg = eventRegRepository.findById(regId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration", regId));
        byte[] png = qrCodeService.generatePng(reg.getQrCodeToken(), 240, 240);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @PostMapping("/events/check-in")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ApiResponse<Map<String, Object>> checkIn(@RequestBody Map<String, String> body) {
        String token = body.get("qrCodeToken");
        EventRegistration reg = eventRegRepository.findByQrCodeToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid QR code token"));
        reg.setCheckedIn(true);
        reg.setCheckedInAt(Instant.now());
        if (reg.getCertificateCode() == null) {
            reg.setCertificateCode("CERT-" + reg.getEvent().getId() + "-" + reg.getId() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }
        eventRegRepository.save(reg);
        return ApiResponse.ok("Checked in: " + reg.getUser().getFullName(), Map.of(
                "attendee", reg.getUser().getFullName(),
                "event", reg.getEvent().getTitle(),
                "certificateCode", reg.getCertificateCode()
        ));
    }

    @GetMapping("/events/{id}/participants")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ApiResponse<List<Map<String, Object>>> eventParticipants(@PathVariable Long id) {
        return ApiResponse.ok(eventRegRepository.findByEventIdOrderByCreatedAtDesc(id).stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("name", r.getUser().getFullName());
            m.put("email", r.getUser().getEmail());
            m.put("teamName", r.getTeamName());
            m.put("qrCodeToken", r.getQrCodeToken());
            m.put("checkedIn", r.isCheckedIn());
            m.put("certificateCode", r.getCertificateCode());
            return m;
        }).toList());
    }

    // ---------- CAMPUS MAP LOCATIONS ----------
    @GetMapping("/locations")
    public ApiResponse<List<CampusLocation>> locations(@RequestParam(required = false) String category) {
        if (category != null && !category.isBlank()) {
            return ApiResponse.ok(locationRepository.findByCategoryOrderByNameAsc(LocationCategory.valueOf(category.toUpperCase())));
        }
        return ApiResponse.ok(locationRepository.findAllByOrderByCategoryAscNameAsc());
    }

    @PostMapping("/locations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CampusLocation>> createLocation(@RequestBody CampusLocation loc) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location added", locationRepository.save(loc)));
    }

    @PutMapping("/locations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CampusLocation> updateLocation(@PathVariable Long id, @RequestBody CampusLocation body) {
        CampusLocation loc = locationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Location", id));
        if (body.getName() != null && !body.getName().isBlank()) loc.setName(body.getName().trim());
        if (body.getCategory() != null) loc.setCategory(body.getCategory());
        loc.setBuildingCode(body.getBuildingCode());
        loc.setFloorInfo(body.getFloorInfo());
        loc.setDescription(body.getDescription());
        loc.setLatitude(body.getLatitude());
        loc.setLongitude(body.getLongitude());
        loc.setDemoLocation(body.isDemoLocation());
        return ApiResponse.ok("Location updated", locationRepository.save(loc));
    }

    @DeleteMapping("/locations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteLocation(@PathVariable Long id) {
        locationRepository.deleteById(id);
        return ApiResponse.message("Location removed");
    }

    // ---------- CLUBS & SPORTS ----------
    @GetMapping("/clubs")
    public ApiResponse<List<Map<String, Object>>> clubs() {
        Long uid = SecurityUtils.currentUserId();
        Map<Long, ClubMembership> myMem = new HashMap<>();
        clubMembershipRepository.findByUserIdOrderByCreatedAtDesc(uid).forEach(cm -> myMem.put(cm.getClub().getId(), cm));
        return ApiResponse.ok(clubRepository.findByActiveTrueOrderByNameAsc().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("category", c.getCategory());
            m.put("description", c.getDescription());
            m.put("facultyCoordinator", c.getFacultyCoordinator());
            m.put("meetingSchedule", c.getMeetingSchedule());
            m.put("announcement", c.getAnnouncement());
            m.put("memberCount", clubMembershipRepository.countByClubIdAndStatus(c.getId(), MembershipStatus.APPROVED));
            ClubMembership mine = myMem.get(c.getId());
            m.put("myStatus", mine != null ? mine.getStatus().name() : null);
            return m;
        }).toList());
    }

    @PostMapping("/clubs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Club>> createClub(@RequestBody Club club) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Club created", clubRepository.save(club)));
    }

    @PostMapping("/clubs/{id}/join")
    public ApiResponse<Map<String, Object>> joinClub(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        Long uid = SecurityUtils.currentUserId();
        if (clubMembershipRepository.findByClubIdAndUserId(id, uid).isPresent()) {
            throw new ConflictException("You have already requested or joined this club");
        }
        ClubMembership cm = new ClubMembership();
        cm.setClub(clubRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Club", id)));
        cm.setUser(userRepository.findById(uid).orElseThrow());
        cm.setMotivation(body != null ? body.get("motivation") : null);
        cm.setStatus(MembershipStatus.PENDING);
        clubMembershipRepository.save(cm);
        return ApiResponse.ok("Membership request submitted", Map.of("id", cm.getId(), "status", cm.getStatus().name()));
    }

    @GetMapping("/sports")
    public ApiResponse<List<SportsTeam>> sportsTeams() {
        return ApiResponse.ok(sportsTeamRepository.findAllByOrderByPointsDescWinsDesc());
    }

    @PostMapping("/sports")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SportsTeam>> createSportsTeam(@RequestBody SportsTeam team) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Sports team added", sportsTeamRepository.save(team)));
    }

    // ---------- LIBRARY ----------
    @GetMapping("/books")
    public ApiResponse<PageResponse<Book>> books(@RequestParam(required = false) String category,
                                                 @RequestParam(required = false) String q,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        String cleanCat = (category == null || category.isBlank()) ? null : category.trim();
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.of(bookRepository.search(cleanCat, cleanQ, PageRequest.of(page, size))));
    }

    @PostMapping("/books")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Book>> createBook(@RequestBody Book b) {
        if (bookRepository.existsByIsbnIgnoreCase(b.getIsbn())) throw new ConflictException("ISBN already exists");
        if (b.getAvailableCopies() <= 0) b.setAvailableCopies(b.getTotalCopies());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Book added to catalog", bookRepository.save(b)));
    }

    @PutMapping("/books/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Book> updateBook(@PathVariable Long id, @RequestBody Book body) {
        Book b = bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Book", id));
        if (body.getIsbn() != null && !body.getIsbn().isBlank()) b.setIsbn(body.getIsbn().trim());
        if (body.getTitle() != null && !body.getTitle().isBlank()) b.setTitle(body.getTitle().trim());
        if (body.getAuthor() != null && !body.getAuthor().isBlank()) b.setAuthor(body.getAuthor().trim());
        if (body.getCategory() != null && !body.getCategory().isBlank()) b.setCategory(body.getCategory().trim());
        b.setPublisher(body.getPublisher());
        b.setPublicationYear(body.getPublicationYear());
        b.setShelfLocation(body.getShelfLocation());
        b.setTotalCopies(body.getTotalCopies());
        b.setAvailableCopies(Math.min(body.getAvailableCopies(), body.getTotalCopies()));
        return ApiResponse.ok("Book updated", bookRepository.save(b));
    }

    @DeleteMapping("/books/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteBook(@PathVariable Long id) {
        bookRepository.deleteById(id);
        return ApiResponse.message("Book deleted");
    }

    @PostMapping("/books/{id}/reserve")
    @Transactional
    public ApiResponse<Map<String, Object>> reserveBook(@PathVariable Long id) {
        Book b = bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Book", id));
        if (b.getAvailableCopies() <= 0) throw new BadRequestException("No copies currently available for reservation");
        BookIssue bi = new BookIssue();
        bi.setBook(b);
        bi.setUser(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        bi.setStatus(BookIssueStatus.RESERVED);
        b.setAvailableCopies(b.getAvailableCopies() - 1);
        bookRepository.save(b);
        bi = bookIssueRepository.save(bi);
        return ApiResponse.ok("Book reserved! Pick it up at the library desk.", Map.of("id", bi.getId(), "status", bi.getStatus().name()));
    }

    @GetMapping("/books/issues")
    public ApiResponse<List<Map<String, Object>>> bookIssues(@RequestParam(defaultValue = "false") boolean all) {
        List<BookIssue> list = (all && SecurityUtils.isAdmin())
                ? bookIssueRepository.findAllByOrderByCreatedAtDesc()
                : bookIssueRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.currentUserId());
        return ApiResponse.ok(list.stream().map(bi -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", bi.getId());
            m.put("bookId", bi.getBook().getId());
            m.put("bookTitle", bi.getBook().getTitle());
            m.put("isbn", bi.getBook().getIsbn());
            m.put("userName", bi.getUser().getFullName());
            m.put("status", bi.getStatus().name());
            m.put("issuedDate", bi.getIssuedDate());
            m.put("dueDate", bi.getDueDate());
            m.put("returnedDate", bi.getReturnedDate());
            return m;
        }).toList());
    }

    @PatchMapping("/books/issues/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> updateBookIssue(@PathVariable Long id, @RequestBody Map<String, String> body) {
        BookIssue bi = bookIssueRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("BookIssue", id));
        BookIssueStatus next = BookIssueStatus.valueOf(body.get("status").toUpperCase());
        BookIssueStatus prev = bi.getStatus();
        bi.setStatus(next);
        if (next == BookIssueStatus.ISSUED) {
            bi.setIssuedDate(LocalDate.now());
            bi.setDueDate(LocalDate.now().plusDays(14));
        } else if (next == BookIssueStatus.RETURNED || next == BookIssueStatus.CANCELLED) {
            if (prev != BookIssueStatus.RETURNED && prev != BookIssueStatus.CANCELLED) {
                Book b = bi.getBook();
                b.setAvailableCopies(Math.min(b.getTotalCopies(), b.getAvailableCopies() + 1));
                bookRepository.save(b);
            }
            if (next == BookIssueStatus.RETURNED) bi.setReturnedDate(LocalDate.now());
        }
        bookIssueRepository.save(bi);
        return ApiResponse.ok("Library record updated", Map.of("id", bi.getId(), "status", bi.getStatus().name()));
    }

    // ---------- PLACEMENTS & INTERNSHIPS ----------
    @GetMapping("/placements")
    public ApiResponse<PageResponse<Map<String, Object>>> placements(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        OpportunityType ot = (type == null || type.isBlank()) ? null : OpportunityType.valueOf(type.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        Set<Long> appliedIds = new HashSet<>();
        if (SecurityUtils.isStudent()) {
            studentRepository.findByUserId(SecurityUtils.currentUserId()).ifPresent(s ->
                    jobAppRepository.findByStudentIdOrderByCreatedAtDesc(s.getId()).forEach(a -> appliedIds.add(a.getOpportunity().getId())));
        }
        return ApiResponse.ok(PageResponse.from(
                placementRepository.search(SecurityUtils.isAdmin(), ot, cleanQ, PageRequest.of(page, size)),
                o -> DtoMapper.opportunity(o, jobAppRepository.countByOpportunityId(o.getId()), appliedIds.contains(o.getId()))));
    }

    @PostMapping("/placements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createPlacement(@RequestBody Map<String, Object> body) {
        PlacementOpportunity o = new PlacementOpportunity();
        o.setCompanyName(String.valueOf(body.get("companyName")));
        o.setRoleTitle(String.valueOf(body.get("roleTitle")));
        o.setOpportunityType(OpportunityType.valueOf(String.valueOf(body.getOrDefault("opportunityType", "INTERNSHIP")).toUpperCase()));
        o.setLocation(body.get("location") == null ? null : String.valueOf(body.get("location")));
        o.setCompensation(body.get("compensation") == null ? null : String.valueOf(body.get("compensation")));
        o.setEligibilityCriteria(body.get("eligibilityCriteria") == null ? null : String.valueOf(body.get("eligibilityCriteria")));
        o.setMinCgpa(Double.parseDouble(String.valueOf(body.getOrDefault("minCgpa", 0))));
        o.setDescription(String.valueOf(body.get("description")));
        o.setPrepResources(body.get("prepResources") == null ? null : String.valueOf(body.get("prepResources")));
        o.setApplicationDeadline(LocalDate.parse(String.valueOf(body.get("applicationDeadline"))));
        o.setPostedBy(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        o = placementRepository.save(o);
        notificationService.notifyAllActive("New Placement Drive: " + o.getCompanyName(),
                o.getRoleTitle() + " (Apply by " + o.getApplicationDeadline() + ")", NotificationType.PLACEMENT, "placements");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Opportunity posted", DtoMapper.opportunity(o, 0, false)));
    }

    @PutMapping("/placements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> updatePlacement(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        PlacementOpportunity o = placementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Opportunity", id));
        if (body.get("companyName") != null && !String.valueOf(body.get("companyName")).isBlank()) o.setCompanyName(String.valueOf(body.get("companyName")).trim());
        if (body.get("roleTitle") != null && !String.valueOf(body.get("roleTitle")).isBlank()) o.setRoleTitle(String.valueOf(body.get("roleTitle")).trim());
        if (body.get("opportunityType") != null) o.setOpportunityType(OpportunityType.valueOf(String.valueOf(body.get("opportunityType")).toUpperCase()));
        if (body.containsKey("location")) o.setLocation(body.get("location") == null ? null : String.valueOf(body.get("location")));
        if (body.containsKey("compensation")) o.setCompensation(body.get("compensation") == null ? null : String.valueOf(body.get("compensation")));
        if (body.containsKey("eligibilityCriteria")) o.setEligibilityCriteria(body.get("eligibilityCriteria") == null ? null : String.valueOf(body.get("eligibilityCriteria")));
        if (body.get("minCgpa") != null && !String.valueOf(body.get("minCgpa")).isBlank()) o.setMinCgpa(Double.parseDouble(String.valueOf(body.get("minCgpa"))));
        if (body.get("description") != null && !String.valueOf(body.get("description")).isBlank()) o.setDescription(String.valueOf(body.get("description")).trim());
        if (body.containsKey("prepResources")) o.setPrepResources(body.get("prepResources") == null ? null : String.valueOf(body.get("prepResources")));
        if (body.get("applicationDeadline") != null && !String.valueOf(body.get("applicationDeadline")).isBlank()) o.setApplicationDeadline(LocalDate.parse(String.valueOf(body.get("applicationDeadline"))));
        if (body.containsKey("active")) o.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        o = placementRepository.save(o);
        return ApiResponse.ok("Opportunity updated", DtoMapper.opportunity(o, jobAppRepository.countByOpportunityId(id), false));
    }

    @DeleteMapping("/placements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deletePlacement(@PathVariable Long id) {
        placementRepository.deleteById(id);
        return ApiResponse.message("Opportunity deleted");
    }

    @PostMapping(value = "/placements/{id}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> applyPlacement(
            @PathVariable Long id,
            @RequestParam(required = false) String coverNote,
            @RequestParam(value = "resume", required = false) MultipartFile resume) {
        PlacementOpportunity o = placementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Opportunity", id));
        Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
        if (jobAppRepository.findByOpportunityIdAndStudentId(id, s.getId()).isPresent()) {
            throw new ConflictException("You have already applied to this opportunity");
        }
        JobApplication app = new JobApplication();
        app.setOpportunity(o);
        app.setStudent(s);
        app.setCoverNote(coverNote);
        if (resume != null && !resume.isEmpty()) {
            var sf = fileStorageService.store(resume, "resumes", FileStorageService.DOCUMENT_EXTENSIONS);
            app.setResumeOriginalName(sf.originalName());
            app.setResumeStoredName(sf.storedPath());
        }
        app = jobAppRepository.save(app);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Application submitted", Map.of("id", app.getId(), "status", app.getStatus().name())));
    }

    @GetMapping("/placements/my-applications")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<Map<String, Object>>> myApplications() {
        Student s = studentRepository.findByUserId(SecurityUtils.currentUserId()).orElseThrow();
        return ApiResponse.ok(jobAppRepository.findByStudentIdOrderByCreatedAtDesc(s.getId()).stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("companyName", a.getOpportunity().getCompanyName());
            m.put("roleTitle", a.getOpportunity().getRoleTitle());
            m.put("opportunityType", a.getOpportunity().getOpportunityType().name());
            m.put("status", a.getStatus().name());
            m.put("statusNote", a.getStatusNote());
            m.put("resumeName", a.getResumeOriginalName());
            m.put("appliedAt", a.getCreatedAt());
            return m;
        }).toList());
    }

    @GetMapping("/placements/{id}/applications")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<Map<String, Object>>> opportunityApplications(@PathVariable Long id) {
        return ApiResponse.ok(jobAppRepository.findByOpportunityIdOrderByCreatedAtDesc(id).stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("studentName", a.getStudent().getUser().getFullName());
            m.put("rollNumber", a.getStudent().getRollNumber());
            m.put("email", a.getStudent().getUser().getEmail());
            m.put("cgpa", a.getStudent().getCgpa());
            m.put("coverNote", a.getCoverNote());
            m.put("resumeName", a.getResumeOriginalName());
            m.put("status", a.getStatus().name());
            return m;
        }).toList());
    }

    @PatchMapping("/placements/applications/{appId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> updateApplicationStatus(@PathVariable Long appId, @RequestBody Map<String, String> body) {
        JobApplication a = jobAppRepository.findById(appId).orElseThrow(() -> new ResourceNotFoundException("Application", appId));
        a.setStatus(ApplicationStatus.valueOf(body.get("status").toUpperCase()));
        a.setStatusNote(body.get("statusNote"));
        jobAppRepository.save(a);
        notificationService.notifyUser(a.getStudent().getUser(),
                "Application Update: " + a.getOpportunity().getCompanyName(),
                "Your application status is now " + a.getStatus().name(), NotificationType.PLACEMENT, "placements");
        return ApiResponse.ok("Application status updated", Map.of("id", a.getId(), "status", a.getStatus().name()));
    }
}
