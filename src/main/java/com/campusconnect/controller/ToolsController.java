package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.ComplaintPriority;
import com.campusconnect.entity.enums.Enums.ComplaintStatus;
import com.campusconnect.entity.enums.Enums.NotificationType;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.AiAssistantService;
import com.campusconnect.service.FileStorageService;
import com.campusconnect.service.NotificationService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/tools")
public class ToolsController {

    private final AiAssistantService aiService;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public ToolsController(AiAssistantService aiService, ConversationRepository conversationRepository,
                           MessageRepository messageRepository, NotificationRepository notificationRepository,
                           ComplaintRepository complaintRepository, UserRepository userRepository,
                           FileStorageService fileStorageService, NotificationService notificationService) {
        this.aiService = aiService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
        this.complaintRepository = complaintRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    // ---------- AI ASSISTANT ----------
    @GetMapping("/ai/status")
    public ApiResponse<Map<String, Object>> aiStatus() {
        return ApiResponse.ok(aiService.status());
    }

    @PostMapping("/ai/chat")
    public ApiResponse<Map<String, Object>> aiChat(@RequestBody Map<String, String> body) {
        String prompt = body.get("prompt");
        if (prompt == null || prompt.isBlank()) throw new BadRequestException("Please enter a question");
        return ApiResponse.ok(aiService.chat(prompt.trim(), body.get("mode"), body.get("context")));
    }

    // ---------- MESSAGING ----------
    @GetMapping("/conversations")
    public ApiResponse<List<Map<String, Object>>> conversations() {
        Long uid = SecurityUtils.currentUserId();
        return ApiResponse.ok(conversationRepository.findByUserId(uid).stream().map(c -> {
            User other = c.getParticipantOne().getId().equals(uid) ? c.getParticipantTwo() : c.getParticipantOne();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("otherUserId", other.getId());
            m.put("otherUserName", other.getFullName());
            m.put("otherUserRole", other.getRole().name());
            m.put("subject", c.getSubject());
            m.put("lastMessageAt", c.getLastMessageAt());
            m.put("unreadCount", messageRepository.countByConversationIdAndSenderIdNotAndReadByRecipientFalse(c.getId(), uid));
            return m;
        }).toList());
    }

    @PostMapping("/conversations")
    public ApiResponse<Map<String, Object>> startConversation(@RequestBody Map<String, Object> body) {
        Long uid = SecurityUtils.currentUserId();
        Long otherId = Long.parseLong(String.valueOf(body.get("recipientId")));
        if (uid.equals(otherId)) throw new BadRequestException("Cannot start a conversation with yourself");
        Conversation conv = conversationRepository.findBetween(uid, otherId).orElseGet(() -> {
            Conversation c = new Conversation();
            c.setParticipantOne(userRepository.findById(uid).orElseThrow());
            c.setParticipantTwo(userRepository.findById(otherId).orElseThrow(() -> new ResourceNotFoundException("User", otherId)));
            c.setSubject(body.get("subject") == null ? "Direct Message" : String.valueOf(body.get("subject")));
            return conversationRepository.save(c);
        });
        return ApiResponse.ok(Map.of("id", conv.getId()));
    }

    @GetMapping("/conversations/{id}/messages")
    @Transactional
    public ApiResponse<List<Map<String, Object>>> messages(@PathVariable Long id) {
        Long uid = SecurityUtils.currentUserId();
        Conversation c = conversationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Conversation", id));
        if (!c.getParticipantOne().getId().equals(uid) && !c.getParticipantTwo().getId().equals(uid)) {
            throw new ForbiddenException("Not a participant in this conversation");
        }
        List<Message> msgs = messageRepository.findByConversationIdOrderByCreatedAtAsc(id);
        for (Message msg : msgs) {
            if (!msg.getSender().getId().equals(uid) && !msg.isReadByRecipient()) {
                msg.setReadByRecipient(true);
                messageRepository.save(msg);
            }
        }
        return ApiResponse.ok(msgs.stream().map(m -> {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("id", m.getId());
            out.put("senderId", m.getSender().getId());
            out.put("senderName", m.getSender().getFullName());
            out.put("content", m.getContent());
            out.put("attachmentOriginalName", m.getAttachmentOriginalName());
            out.put("hasAttachment", m.getAttachmentStoredName() != null);
            out.put("createdAt", m.getCreatedAt());
            return out;
        }).toList());
    }

    @PostMapping(value = "/conversations/{id}/messages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendMessage(
            @PathVariable Long id,
            @RequestParam String content,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        Long uid = SecurityUtils.currentUserId();
        Conversation c = conversationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Conversation", id));
        if (!c.getParticipantOne().getId().equals(uid) && !c.getParticipantTwo().getId().equals(uid)) {
            throw new ForbiddenException("Not a participant in this conversation");
        }
        User sender = userRepository.findById(uid).orElseThrow();
        User recipient = c.getParticipantOne().getId().equals(uid) ? c.getParticipantTwo() : c.getParticipantOne();
        Message m = new Message();
        m.setConversation(c);
        m.setSender(sender);
        m.setContent(content.trim());
        if (file != null && !file.isEmpty()) {
            var sf = fileStorageService.store(file, "messages", FileStorageService.ALL_ALLOWED_EXTENSIONS);
            m.setAttachmentOriginalName(sf.originalName());
            m.setAttachmentStoredName(sf.storedPath());
        }
        m = messageRepository.save(m);
        c.setLastMessageAt(Instant.now());
        conversationRepository.save(c);
        notificationService.notifyUser(recipient, "New message from " + sender.getFullName(),
                content.length() > 100 ? content.substring(0, 100) + "..." : content, NotificationType.MESSAGE, "messages");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Message sent", Map.of("id", m.getId())));
    }

    @GetMapping("/messages/{msgId}/attachment")
    public ResponseEntity<Resource> downloadMessageAttachment(@PathVariable Long msgId) {
        Message m = messageRepository.findById(msgId).orElseThrow(() -> new ResourceNotFoundException("Message", msgId));
        Long uid = SecurityUtils.currentUserId();
        Conversation c = m.getConversation();
        if (!c.getParticipantOne().getId().equals(uid) && !c.getParticipantTwo().getId().equals(uid)) {
            throw new ForbiddenException("Not authorized to download this attachment");
        }
        Resource res = fileStorageService.loadAsResource(m.getAttachmentStoredName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeFor(m.getAttachmentStoredName())))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + m.getAttachmentOriginalName() + "\"")
                .body(res);
    }

    // ---------- NOTIFICATIONS ----------
    @GetMapping("/notifications")
    public ApiResponse<Map<String, Object>> notifications() {
        Long uid = SecurityUtils.currentUserId();
        var list = notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(uid).stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("message", n.getMessage());
            m.put("type", n.getType().name());
            m.put("linkSection", n.getLinkSection());
            m.put("read", n.isReadFlag());
            m.put("createdAt", n.getCreatedAt());
            return m;
        }).toList();
        return ApiResponse.ok(Map.of("unreadCount", notificationRepository.countByUserIdAndReadFlagFalse(uid), "items", list));
    }

    @PatchMapping("/notifications/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        Notification n = notificationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (!n.getUser().getId().equals(SecurityUtils.currentUserId())) throw new ForbiddenException("Not your notification");
        n.setReadFlag(true);
        notificationRepository.save(n);
        return ApiResponse.message("Notification marked read");
    }

    @PostMapping("/notifications/read-all")
    @Transactional
    public ApiResponse<Void> markAllRead() {
        Long uid = SecurityUtils.currentUserId();
        notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(uid).forEach(n -> {
            if (!n.isReadFlag()) { n.setReadFlag(true); notificationRepository.save(n); }
        });
        return ApiResponse.message("All notifications marked read");
    }

    // ---------- COMPLAINTS / HELP & SUPPORT ----------
    @GetMapping("/complaints")
    public ApiResponse<List<Map<String, Object>>> complaints(@RequestParam(defaultValue = "false") boolean all) {
        List<Complaint> list = (all && SecurityUtils.isAdmin())
                ? complaintRepository.findAllByOrderByCreatedAtDesc()
                : complaintRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.currentUserId());
        return ApiResponse.ok(list.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("userName", c.getUser().getFullName());
            m.put("userRole", c.getUser().getRole().name());
            m.put("category", c.getCategory());
            m.put("subject", c.getSubject());
            m.put("description", c.getDescription());
            m.put("priority", c.getPriority().name());
            m.put("status", c.getStatus().name());
            m.put("adminResponse", c.getAdminResponse());
            m.put("createdAt", c.getCreatedAt());
            return m;
        }).toList());
    }

    @PostMapping("/complaints")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createComplaint(@RequestBody Map<String, String> body) {
        Complaint c = new Complaint();
        c.setUser(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        c.setCategory(body.getOrDefault("category", "GENERAL"));
        c.setSubject(body.get("subject"));
        c.setDescription(body.get("description"));
        c.setPriority(ComplaintPriority.valueOf(body.getOrDefault("priority", "MEDIUM").toUpperCase()));
        c = complaintRepository.save(c);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Support ticket submitted", Map.of("id", c.getId())));
    }

    @PatchMapping("/complaints/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> respondComplaint(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Complaint c = complaintRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Complaint", id));
        c.setStatus(ComplaintStatus.valueOf(body.getOrDefault("status", "IN_PROGRESS").toUpperCase()));
        c.setAdminResponse(body.get("adminResponse"));
        c.setAssignedTo(userRepository.findById(SecurityUtils.currentUserId()).orElse(null));
        complaintRepository.save(c);
        notificationService.notifyUser(c.getUser(), "Support Ticket Update: " + c.getSubject(),
                "Status changed to " + c.getStatus().name(), NotificationType.SYSTEM, "support");
        return ApiResponse.ok("Ticket updated", Map.of("id", c.getId(), "status", c.getStatus().name()));
    }
}
