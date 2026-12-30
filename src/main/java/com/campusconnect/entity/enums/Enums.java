package com.campusconnect.entity.enums;

public final class Enums {
    private Enums() {}

    public enum Role { STUDENT, FACULTY, ADMIN }

    public enum AttendanceStatus { PRESENT, ABSENT, LATE, EXCUSED }

    public enum AssignmentStatus { DRAFT, PUBLISHED, CLOSED }

    public enum SubmissionStatus { SUBMITTED, LATE, GRADED, RETURNED }

    public enum AnnouncementCategory { GENERAL, DEPARTMENT, CLASS, EXAMINATION, HOLIDAY, PLACEMENT, ALERT }

    public enum EventCategory { TECHNICAL, CULTURAL, SPORTS, WORKSHOP, SEMINAR, OTHER }

    public enum PostCategory { DISCUSSION, ACADEMIC, ACHIEVEMENT, STUDY_GROUP, DEPARTMENT, POLL }

    public enum ReportStatus { OPEN, REVIEWED, RESOLVED, DISMISSED }

    public enum ListingType { SELL, RENT }

    public enum ListingCategory { BOOKS, STATIONERY, CALCULATORS, EQUIPMENT, ELECTRONICS, OTHER }

    public enum ListingStatus { AVAILABLE, RESERVED, SOLD, REMOVED }

    public enum LostFoundType { LOST, FOUND }

    public enum LostFoundStatus { OPEN, CLAIMED, RESOLVED, CLOSED }

    public enum ClaimStatus { PENDING, APPROVED, REJECTED }

    public enum MembershipStatus { PENDING, APPROVED, REJECTED }

    public enum BookIssueStatus { RESERVED, ISSUED, RETURNED, OVERDUE, CANCELLED }

    public enum OpportunityType { INTERNSHIP, FULL_TIME, PART_TIME, APPRENTICESHIP }

    public enum ApplicationStatus { APPLIED, SHORTLISTED, INTERVIEW, SELECTED, REJECTED, WITHDRAWN }

    public enum NotificationType { ASSIGNMENT, ATTENDANCE, ANNOUNCEMENT, EVENT, PLACEMENT, MESSAGE, SYSTEM, LIBRARY, COMMUNITY }

    public enum ComplaintStatus { OPEN, IN_PROGRESS, RESOLVED, REJECTED }

    public enum ComplaintPriority { LOW, MEDIUM, HIGH, URGENT }

    public enum LocationCategory { BUILDING, CLASSROOM, LAB, LIBRARY, CANTEEN, ADMIN, SPORTS, WASHROOM, DEPARTMENT, AUDITORIUM, PARKING, HOSTEL }

    public enum DayOfWeekShort { MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY }

    public enum ExamType { MIDTERM, FINAL, QUIZ, PRACTICAL, UNIT_TEST }
}
