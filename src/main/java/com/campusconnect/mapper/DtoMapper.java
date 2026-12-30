package com.campusconnect.mapper;

import com.campusconnect.entity.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps JPA entities to safe, flat JSON-friendly maps without exposing secrets or lazy proxies.
 */
public final class DtoMapper {
    private DtoMapper() {}

    public static Map<String, Object> user(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("email", u.getEmail());
        m.put("fullName", u.getFullName());
        m.put("phone", u.getPhone());
        m.put("role", u.getRole().name());
        m.put("avatarUrl", u.getAvatarUrl());
        m.put("bio", u.getBio());
        m.put("active", u.isActive());
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public static Map<String, Object> department(Department d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("code", d.getCode());
        m.put("name", d.getName());
        m.put("description", d.getDescription());
        m.put("headOfDepartment", d.getHeadOfDepartment());
        m.put("active", d.isActive());
        return m;
    }

    public static Map<String, Object> course(Course c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("code", c.getCode());
        m.put("name", c.getName());
        m.put("departmentId", c.getDepartment().getId());
        m.put("departmentName", c.getDepartment().getName());
        m.put("durationYears", c.getDurationYears());
        m.put("totalSemesters", c.getTotalSemesters());
        m.put("description", c.getDescription());
        m.put("active", c.isActive());
        return m;
    }

    public static Map<String, Object> classGroup(ClassGroup cg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", cg.getId());
        m.put("name", cg.getName());
        m.put("courseId", cg.getCourse().getId());
        m.put("courseName", cg.getCourse().getName());
        m.put("departmentId", cg.getDepartment().getId());
        m.put("departmentName", cg.getDepartment().getName());
        m.put("academicYear", cg.getAcademicYear());
        m.put("semester", cg.getSemester());
        m.put("section", cg.getSection());
        m.put("classroom", cg.getClassroom());
        m.put("active", cg.isActive());
        return m;
    }

    public static Map<String, Object> student(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("userId", s.getUser().getId());
        m.put("fullName", s.getUser().getFullName());
        m.put("email", s.getUser().getEmail());
        m.put("phone", s.getUser().getPhone());
        m.put("bio", s.getUser().getBio());
        m.put("active", s.getUser().isActive());
        m.put("rollNumber", s.getRollNumber());
        m.put("departmentId", s.getDepartment() != null ? s.getDepartment().getId() : null);
        m.put("departmentName", s.getDepartment() != null ? s.getDepartment().getName() : null);
        m.put("courseId", s.getCourse() != null ? s.getCourse().getId() : null);
        m.put("courseName", s.getCourse() != null ? s.getCourse().getName() : null);
        m.put("classId", s.getClassGroup() != null ? s.getClassGroup().getId() : null);
        m.put("className", s.getClassGroup() != null ? s.getClassGroup().getName() : null);
        m.put("currentSemester", s.getCurrentSemester());
        m.put("academicYear", s.getAcademicYear());
        m.put("admissionYear", s.getAdmissionYear());
        m.put("cgpa", s.getCgpa());
        m.put("guardianName", s.getGuardianName());
        m.put("guardianPhone", s.getGuardianPhone());
        m.put("address", s.getAddress());
        m.put("skills", s.getSkills());
        return m;
    }

    public static Map<String, Object> faculty(Faculty f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("userId", f.getUser().getId());
        m.put("fullName", f.getUser().getFullName());
        m.put("email", f.getUser().getEmail());
        m.put("phone", f.getUser().getPhone());
        m.put("bio", f.getUser().getBio());
        m.put("active", f.getUser().isActive());
        m.put("employeeId", f.getEmployeeId());
        m.put("departmentId", f.getDepartment() != null ? f.getDepartment().getId() : null);
        m.put("departmentName", f.getDepartment() != null ? f.getDepartment().getName() : null);
        m.put("designation", f.getDesignation());
        m.put("specialization", f.getSpecialization());
        m.put("qualification", f.getQualification());
        m.put("officeRoom", f.getOfficeRoom());
        m.put("officeHours", f.getOfficeHours());
        return m;
    }

    public static Map<String, Object> subject(Subject s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("code", s.getCode());
        m.put("name", s.getName());
        m.put("departmentId", s.getDepartment().getId());
        m.put("departmentName", s.getDepartment().getName());
        m.put("courseId", s.getCourse() != null ? s.getCourse().getId() : null);
        m.put("classId", s.getClassGroup() != null ? s.getClassGroup().getId() : null);
        m.put("className", s.getClassGroup() != null ? s.getClassGroup().getName() : null);
        m.put("facultyId", s.getFaculty() != null ? s.getFaculty().getId() : null);
        m.put("facultyName", s.getFaculty() != null ? s.getFaculty().getUser().getFullName() : "Unassigned");
        m.put("semester", s.getSemester());
        m.put("credits", s.getCredits());
        m.put("description", s.getDescription());
        m.put("minAttendancePercentage", s.getMinAttendancePercentage());
        return m;
    }

    public static Map<String, Object> timetable(Timetable t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("classId", t.getClassGroup().getId());
        m.put("className", t.getClassGroup().getName());
        m.put("subjectId", t.getSubject().getId());
        m.put("subjectCode", t.getSubject().getCode());
        m.put("subjectName", t.getSubject().getName());
        m.put("facultyId", t.getFaculty() != null ? t.getFaculty().getId() : null);
        m.put("facultyName", t.getFaculty() != null ? t.getFaculty().getUser().getFullName() : "TBA");
        m.put("dayOfWeek", t.getDayOfWeek().name());
        m.put("startTime", t.getStartTime().toString());
        m.put("endTime", t.getEndTime().toString());
        m.put("room", t.getRoom());
        m.put("sessionType", t.getSessionType());
        m.put("notes", t.getNotes());
        return m;
    }

    public static Map<String, Object> studyMaterial(StudyMaterial sm) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sm.getId());
        m.put("title", sm.getTitle());
        m.put("description", sm.getDescription());
        m.put("subjectId", sm.getSubject().getId());
        m.put("subjectCode", sm.getSubject().getCode());
        m.put("subjectName", sm.getSubject().getName());
        m.put("facultyId", sm.getFaculty().getId());
        m.put("facultyName", sm.getFaculty().getUser().getFullName());
        m.put("semester", sm.getSemester());
        m.put("category", sm.getCategory());
        m.put("originalFileName", sm.getOriginalFileName());
        m.put("fileType", sm.getFileType());
        m.put("fileSize", sm.getFileSize());
        m.put("downloadCount", sm.getDownloadCount());
        m.put("downloadUrl", "/api/v1/academic/materials/" + sm.getId() + "/download");
        m.put("createdAt", sm.getCreatedAt());
        return m;
    }

    public static Map<String, Object> assignment(Assignment a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("description", a.getDescription());
        m.put("subjectId", a.getSubject().getId());
        m.put("subjectCode", a.getSubject().getCode());
        m.put("subjectName", a.getSubject().getName());
        m.put("facultyId", a.getFaculty().getId());
        m.put("facultyName", a.getFaculty().getUser().getFullName());
        m.put("dueDate", a.getDueDate().toString());
        m.put("maxMarks", a.getMaxMarks());
        m.put("allowLateSubmission", a.isAllowLateSubmission());
        m.put("status", a.getStatus().name());
        m.put("attachmentOriginalName", a.getAttachmentOriginalName());
        m.put("hasAttachment", a.getAttachmentStoredName() != null);
        m.put("createdAt", a.getCreatedAt());
        return m;
    }

    public static Map<String, Object> submission(AssignmentSubmission s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("assignmentId", s.getAssignment().getId());
        m.put("assignmentTitle", s.getAssignment().getTitle());
        m.put("maxMarks", s.getAssignment().getMaxMarks());
        m.put("subjectCode", s.getAssignment().getSubject().getCode());
        m.put("studentId", s.getStudent().getId());
        m.put("studentName", s.getStudent().getUser().getFullName());
        m.put("rollNumber", s.getStudent().getRollNumber());
        m.put("submissionText", s.getSubmissionText());
        m.put("fileOriginalName", s.getFileOriginalName());
        m.put("hasFile", s.getFileStoredName() != null);
        m.put("submittedAt", s.getSubmittedAt());
        m.put("late", s.isLate());
        m.put("status", s.getStatus().name());
        m.put("marksObtained", s.getMarksObtained());
        m.put("feedback", s.getFeedback());
        m.put("gradedAt", s.getGradedAt());
        return m;
    }

    public static Map<String, Object> announcement(Announcement a, boolean read) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("content", a.getContent());
        m.put("category", a.getCategory().name());
        m.put("priority", a.getPriority());
        m.put("authorId", a.getAuthor().getId());
        m.put("authorName", a.getAuthor().getFullName());
        m.put("authorRole", a.getAuthor().getRole().name());
        m.put("departmentId", a.getDepartment() != null ? a.getDepartment().getId() : null);
        m.put("departmentName", a.getDepartment() != null ? a.getDepartment().getName() : "All Departments");
        m.put("classId", a.getClassGroup() != null ? a.getClassGroup().getId() : null);
        m.put("pinned", a.isPinned());
        m.put("attachmentOriginalName", a.getAttachmentOriginalName());
        m.put("hasAttachment", a.getAttachmentStoredName() != null);
        m.put("read", read);
        m.put("createdAt", a.getCreatedAt());
        return m;
    }

    public static Map<String, Object> event(Event e, long registeredCount, boolean isRegistered, EventRegistration myReg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("title", e.getTitle());
        m.put("description", e.getDescription());
        m.put("category", e.getCategory().name());
        m.put("venue", e.getVenue());
        m.put("eventDate", e.getEventDate().toString());
        m.put("endDate", e.getEndDate() != null ? e.getEndDate().toString() : null);
        m.put("registrationDeadline", e.getRegistrationDeadline() != null ? e.getRegistrationDeadline().toString() : null);
        m.put("maxParticipants", e.getMaxParticipants());
        m.put("teamEvent", e.isTeamEvent());
        m.put("organizer", e.getOrganizer());
        m.put("imageUrl", e.getImageUrl());
        m.put("active", e.isActive());
        m.put("registeredCount", registeredCount);
        m.put("registered", isRegistered);
        if (myReg != null) {
            m.put("registrationId", myReg.getId());
            m.put("qrCodeToken", myReg.getQrCodeToken());
            m.put("checkedIn", myReg.isCheckedIn());
            m.put("certificateCode", myReg.getCertificateCode());
        }
        return m;
    }

    public static Map<String, Object> listing(MarketplaceListing l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("sellerId", l.getSeller().getId());
        m.put("sellerName", l.getSeller().getFullName());
        m.put("sellerEmail", l.getSeller().getEmail());
        m.put("title", l.getTitle());
        m.put("description", l.getDescription());
        m.put("category", l.getCategory().name());
        m.put("listingType", l.getListingType().name());
        m.put("price", l.getPrice());
        m.put("itemCondition", l.getItemCondition());
        m.put("imageUrl", l.getImageStoredName() != null ? "/api/v1/files/view?path=" + l.getImageStoredName() : null);
        m.put("contactNote", l.getContactNote());
        m.put("status", l.getStatus().name());
        m.put("flagged", l.isFlagged());
        m.put("createdAt", l.getCreatedAt());
        return m;
    }

    public static Map<String, Object> lostFound(LostFoundItem i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("reporterId", i.getReporter().getId());
        m.put("reporterName", i.getReporter().getFullName());
        m.put("type", i.getType().name());
        m.put("title", i.getTitle());
        m.put("description", i.getDescription());
        m.put("category", i.getCategory());
        m.put("locationDescription", i.getLocationDescription());
        m.put("itemDate", i.getItemDate().toString());
        m.put("imageUrl", i.getImageStoredName() != null ? "/api/v1/files/view?path=" + i.getImageStoredName() : null);
        m.put("status", i.getStatus().name());
        m.put("createdAt", i.getCreatedAt());
        return m;
    }

    public static Map<String, Object> opportunity(PlacementOpportunity o, long appCount, boolean applied) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("companyName", o.getCompanyName());
        m.put("roleTitle", o.getRoleTitle());
        m.put("opportunityType", o.getOpportunityType().name());
        m.put("location", o.getLocation());
        m.put("compensation", o.getCompensation());
        m.put("eligibilityCriteria", o.getEligibilityCriteria());
        m.put("minCgpa", o.getMinCgpa());
        m.put("description", o.getDescription());
        m.put("prepResources", o.getPrepResources());
        m.put("applicationDeadline", o.getApplicationDeadline().toString());
        m.put("active", o.isActive());
        m.put("applicationCount", appCount);
        m.put("applied", applied);
        m.put("createdAt", o.getCreatedAt());
        return m;
    }
}
