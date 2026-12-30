package com.campusconnect.controller;

import com.campusconnect.dto.common.ApiResponse;
import com.campusconnect.dto.common.PageResponse;
import com.campusconnect.entity.*;
import com.campusconnect.entity.enums.Enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.mapper.DtoMapper;
import com.campusconnect.repository.*;
import com.campusconnect.security.SecurityUtils;
import com.campusconnect.service.FileStorageService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/community")
public class CommunityController {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final PollOptionRepository pollOptionRepository;
    private final PollVoteRepository pollVoteRepository;
    private final ContentReportRepository reportRepository;
    private final MarketplaceListingRepository listingRepository;
    private final LostFoundItemRepository lostFoundRepository;
    private final ClaimRequestRepository claimRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public CommunityController(PostRepository postRepository, CommentRepository commentRepository,
                               PostLikeRepository postLikeRepository, PollOptionRepository pollOptionRepository,
                               PollVoteRepository pollVoteRepository, ContentReportRepository reportRepository,
                               MarketplaceListingRepository listingRepository, LostFoundItemRepository lostFoundRepository,
                               ClaimRequestRepository claimRepository, DepartmentRepository departmentRepository,
                               UserRepository userRepository, FileStorageService fileStorageService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.postLikeRepository = postLikeRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.pollVoteRepository = pollVoteRepository;
        this.reportRepository = reportRepository;
        this.listingRepository = listingRepository;
        this.lostFoundRepository = lostFoundRepository;
        this.claimRepository = claimRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    // ---------- POSTS / POLLS ----------
    @GetMapping("/posts")
    public ApiResponse<PageResponse<Map<String, Object>>> listPosts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PostCategory cat = (category == null || category.isBlank()) ? null : PostCategory.valueOf(category.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        Long uid = SecurityUtils.currentUserId();
        return ApiResponse.ok(PageResponse.from(
                postRepository.search(SecurityUtils.isAdmin(), cat, deptId, cleanQ, PageRequest.of(page, size)),
                p -> mapPost(p, uid)));
    }

    @PostMapping(value = "/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createPost(
            @RequestParam(required = false) String title,
            @RequestParam String content,
            @RequestParam(defaultValue = "DISCUSSION") String category,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String studyGroupName,
            @RequestParam(required = false) List<String> pollOptions,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        User author = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        Post p = new Post();
        p.setAuthor(author);
        p.setTitle(title);
        p.setContent(content.trim());
        p.setCategory(PostCategory.valueOf(category.toUpperCase()));
        p.setStudyGroupName(studyGroupName);
        if (departmentId != null) p.setDepartment(departmentRepository.findById(departmentId).orElse(null));
        if (image != null && !image.isEmpty()) {
            p.setImageStoredName(fileStorageService.store(image, "posts", FileStorageService.IMAGE_EXTENSIONS).storedPath());
        }
        p = postRepository.save(p);
        if (p.getCategory() == PostCategory.POLL && pollOptions != null) {
            for (String opt : pollOptions) {
                if (opt != null && !opt.isBlank()) {
                    PollOption po = new PollOption();
                    po.setPost(p);
                    po.setOptionText(opt.trim());
                    pollOptionRepository.save(po);
                }
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Post published", mapPost(p, author.getId())));
    }

    @PostMapping("/posts/{id}/like")
    @Transactional
    public ApiResponse<Map<String, Object>> toggleLike(@PathVariable Long id) {
        Post p = postRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Post", id));
        Long uid = SecurityUtils.currentUserId();
        var existing = postLikeRepository.findByPostIdAndUserId(id, uid);
        boolean liked;
        if (existing.isPresent()) {
            postLikeRepository.delete(existing.get());
            p.setLikeCount(Math.max(0, p.getLikeCount() - 1));
            liked = false;
        } else {
            PostLike pl = new PostLike();
            pl.setPost(p);
            pl.setUser(userRepository.findById(uid).orElseThrow());
            postLikeRepository.save(pl);
            p.setLikeCount(p.getLikeCount() + 1);
            liked = true;
        }
        postRepository.save(p);
        return ApiResponse.ok(Map.of("liked", liked, "likeCount", p.getLikeCount()));
    }

    @PostMapping("/posts/{id}/share")
    public ApiResponse<Map<String, Object>> sharePost(@PathVariable Long id) {
        Post p = postRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Post", id));
        p.setShareCount(p.getShareCount() + 1);
        postRepository.save(p);
        return ApiResponse.ok(Map.of("shareCount", p.getShareCount()));
    }

    @GetMapping("/posts/{id}/comments")
    public ApiResponse<List<Map<String, Object>>> getComments(@PathVariable Long id) {
        return ApiResponse.ok(commentRepository.findByPostIdAndHiddenFalseOrderByCreatedAtAsc(id).stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("authorName", c.getAuthor().getFullName());
            m.put("authorRole", c.getAuthor().getRole().name());
            m.put("content", c.getContent());
            m.put("createdAt", c.getCreatedAt());
            return m;
        }).toList());
    }

    @PostMapping("/posts/{id}/comments")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> addComment(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Post p = postRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Post", id));
        String content = body.get("content");
        if (content == null || content.isBlank()) throw new BadRequestException("Comment cannot be empty");
        Comment c = new Comment();
        c.setPost(p);
        c.setAuthor(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        c.setContent(content.trim());
        commentRepository.save(c);
        p.setCommentCount(p.getCommentCount() + 1);
        postRepository.save(p);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Comment added", Map.of("id", c.getId(), "commentCount", p.getCommentCount())));
    }

    @PostMapping("/posts/{postId}/vote/{optionId}")
    @Transactional
    public ApiResponse<Map<String, Object>> votePoll(@PathVariable Long postId, @PathVariable Long optionId) {
        Long uid = SecurityUtils.currentUserId();
        if (pollVoteRepository.existsByPostIdAndUserId(postId, uid)) {
            throw new BadRequestException("You have already voted on this poll");
        }
        Post p = postRepository.findById(postId).orElseThrow(() -> new ResourceNotFoundException("Post", postId));
        PollOption po = pollOptionRepository.findById(optionId).orElseThrow(() -> new ResourceNotFoundException("Poll option", optionId));
        PollVote pv = new PollVote();
        pv.setPost(p);
        pv.setOption(po);
        pv.setUser(userRepository.findById(uid).orElseThrow());
        pollVoteRepository.save(pv);
        po.setVoteCount(po.getVoteCount() + 1);
        pollOptionRepository.save(po);
        return ApiResponse.ok("Vote recorded", mapPost(p, uid));
    }

    @PostMapping("/report")
    public ResponseEntity<ApiResponse<Void>> reportContent(@RequestBody Map<String, Object> body) {
        String targetType = String.valueOf(body.get("targetType")).toUpperCase();
        Long targetId = Long.parseLong(String.valueOf(body.get("targetId")));
        String reason = String.valueOf(body.get("reason"));
        ContentReport r = new ContentReport();
        r.setReporter(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        r.setTargetType(targetType);
        r.setTargetId(targetId);
        r.setReason(reason);
        reportRepository.save(r);
        if ("POST".equals(targetType)) postRepository.findById(targetId).ifPresent(p -> { p.setFlagged(true); postRepository.save(p); });
        if ("LISTING".equals(targetType)) listingRepository.findById(targetId).ifPresent(l -> { l.setFlagged(true); listingRepository.save(l); });
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.message("Report submitted for moderation review"));
    }

    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> deletePost(@PathVariable Long id) {
        Post p = postRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Post", id));
        if (!p.getAuthor().getId().equals(SecurityUtils.currentUserId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("Not authorized to delete this post");
        }
        postRepository.delete(p);
        return ApiResponse.message("Post deleted");
    }

    // ---------- MARKETPLACE ----------
    @GetMapping("/marketplace")
    public ApiResponse<PageResponse<Map<String, Object>>> listMarketplace(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ListingCategory cat = (category == null || category.isBlank()) ? null : ListingCategory.valueOf(category.toUpperCase());
        ListingType lt = (type == null || type.isBlank()) ? null : ListingType.valueOf(type.toUpperCase());
        ListingStatus ls = (status == null || status.isBlank()) ? null : ListingStatus.valueOf(status.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.from(
                listingRepository.search(SecurityUtils.isAdmin(), cat, lt, ls, cleanQ, PageRequest.of(page, size)),
                DtoMapper::listing));
    }

    @PostMapping(value = "/marketplace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> createListing(
            @RequestParam String title, @RequestParam String description,
            @RequestParam String category, @RequestParam(defaultValue = "SELL") String listingType,
            @RequestParam BigDecimal price, @RequestParam(required = false) String itemCondition,
            @RequestParam(required = false) String contactNote,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        MarketplaceListing l = new MarketplaceListing();
        l.setSeller(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        l.setTitle(title.trim());
        l.setDescription(description.trim());
        l.setCategory(ListingCategory.valueOf(category.toUpperCase()));
        l.setListingType(ListingType.valueOf(listingType.toUpperCase()));
        l.setPrice(price);
        l.setItemCondition(itemCondition);
        l.setContactNote(contactNote);
        if (image != null && !image.isEmpty()) {
            l.setImageStoredName(fileStorageService.store(image, "marketplace", FileStorageService.IMAGE_EXTENSIONS).storedPath());
        }
        l = listingRepository.save(l);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Listing posted", DtoMapper.listing(l)));
    }

    @PatchMapping("/marketplace/{id}/status")
    public ApiResponse<Map<String, Object>> updateListingStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        MarketplaceListing l = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Listing", id));
        if (!l.getSeller().getId().equals(SecurityUtils.currentUserId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("Not authorized to update this listing");
        }
        l.setStatus(ListingStatus.valueOf(body.get("status").toUpperCase()));
        listingRepository.save(l);
        return ApiResponse.ok("Listing status updated", DtoMapper.listing(l));
    }

    // ---------- LOST AND FOUND ----------
    @GetMapping("/lost-found")
    public ApiResponse<PageResponse<Map<String, Object>>> listLostFound(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        LostFoundType lt = (type == null || type.isBlank()) ? null : LostFoundType.valueOf(type.toUpperCase());
        LostFoundStatus ls = (status == null || status.isBlank()) ? null : LostFoundStatus.valueOf(status.toUpperCase());
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return ApiResponse.ok(PageResponse.from(
                lostFoundRepository.search(lt, ls, cleanQ, PageRequest.of(page, size)),
                DtoMapper::lostFound));
    }

    @PostMapping(value = "/lost-found", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> reportLostFound(
            @RequestParam String type, @RequestParam String title, @RequestParam String description,
            @RequestParam String category, @RequestParam String locationDescription,
            @RequestParam String itemDate,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        LostFoundItem i = new LostFoundItem();
        i.setReporter(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        i.setType(LostFoundType.valueOf(type.toUpperCase()));
        i.setTitle(title.trim());
        i.setDescription(description.trim());
        i.setCategory(category.trim());
        i.setLocationDescription(locationDescription.trim());
        i.setItemDate(LocalDate.parse(itemDate));
        if (image != null && !image.isEmpty()) {
            i.setImageStoredName(fileStorageService.store(image, "lostfound", FileStorageService.IMAGE_EXTENSIONS).storedPath());
        }
        i = lostFoundRepository.save(i);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Item reported", DtoMapper.lostFound(i)));
    }

    @PostMapping("/lost-found/{itemId}/claim")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitClaim(@PathVariable Long itemId, @RequestBody Map<String, String> body) {
        LostFoundItem i = lostFoundRepository.findById(itemId).orElseThrow(() -> new ResourceNotFoundException("Item", itemId));
        ClaimRequest cr = new ClaimRequest();
        cr.setItem(i);
        cr.setClaimant(userRepository.findById(SecurityUtils.currentUserId()).orElseThrow());
        cr.setMessage(body.getOrDefault("message", ""));
        cr = claimRepository.save(cr);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Claim request submitted", Map.of("id", cr.getId(), "status", cr.getStatus().name())));
    }

    @GetMapping("/lost-found/claims")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listClaims() {
        return ApiResponse.ok(claimRepository.findAllByOrderByCreatedAtDesc().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("itemId", c.getItem().getId());
            m.put("itemTitle", c.getItem().getTitle());
            m.put("itemType", c.getItem().getType().name());
            m.put("claimantName", c.getClaimant().getFullName());
            m.put("message", c.getMessage());
            m.put("status", c.getStatus().name());
            m.put("createdAt", c.getCreatedAt());
            return m;
        }).toList());
    }

    @PatchMapping("/lost-found/claims/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> reviewClaim(@PathVariable Long id, @RequestBody Map<String, String> body) {
        ClaimRequest cr = claimRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Claim", id));
        ClaimStatus st = ClaimStatus.valueOf(body.get("status").toUpperCase());
        cr.setStatus(st);
        cr.setReviewerNote(body.get("reviewerNote"));
        claimRepository.save(cr);
        if (st == ClaimStatus.APPROVED) {
            LostFoundItem item = cr.getItem();
            item.setStatus(LostFoundStatus.RESOLVED);
            lostFoundRepository.save(item);
        }
        return ApiResponse.ok("Claim updated", Map.of("id", cr.getId(), "status", cr.getStatus().name()));
    }

    private Map<String, Object> mapPost(Post p, Long uid) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("authorId", p.getAuthor().getId());
        m.put("authorName", p.getAuthor().getFullName());
        m.put("authorRole", p.getAuthor().getRole().name());
        m.put("departmentName", p.getDepartment() != null ? p.getDepartment().getName() : "Campus-wide");
        m.put("title", p.getTitle());
        m.put("content", p.getContent());
        m.put("category", p.getCategory().name());
        m.put("studyGroupName", p.getStudyGroupName());
        m.put("imageUrl", p.getImageStoredName() != null ? "/api/v1/files/view?path=" + p.getImageStoredName() : null);
        m.put("likeCount", p.getLikeCount());
        m.put("commentCount", p.getCommentCount());
        m.put("shareCount", p.getShareCount());
        m.put("liked", postLikeRepository.existsByPostIdAndUserId(p.getId(), uid));
        m.put("flagged", p.isFlagged());
        m.put("hidden", p.isHidden());
        m.put("createdAt", p.getCreatedAt());
        if (p.getCategory() == PostCategory.POLL) {
            var opts = pollOptionRepository.findByPostIdOrderByIdAsc(p.getId());
            m.put("pollOptions", opts.stream().map(o -> Map.of("id", o.getId(), "text", o.getOptionText(), "votes", o.getVoteCount())).toList());
            m.put("hasVoted", pollVoteRepository.existsByPostIdAndUserId(p.getId(), uid));
        }
        return m;
    }
}
