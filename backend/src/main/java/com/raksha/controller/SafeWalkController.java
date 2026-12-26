package com.raksha.controller;

import com.raksha.entity.SafeWalkSession;
import com.raksha.entity.SosAlert;
import com.raksha.entity.User;
import com.raksha.repository.EmergencyContactRepository;
import com.raksha.repository.SafeWalkSessionRepository;
import com.raksha.repository.SosAlertRepository;
import com.raksha.service.ActivityService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;

@RestController
@RequestMapping("/api/safewalk")
@Transactional
public class SafeWalkController {

    private static final Logger log = LoggerFactory.getLogger(SafeWalkController.class);

    private final SafeWalkSessionRepository walkRepo;
    private final SosAlertRepository sosRepo;
    private final EmergencyContactRepository contactRepo;
    private final ActivityService activityService;

    public SafeWalkController(SafeWalkSessionRepository walkRepo, SosAlertRepository sosRepo,
                              EmergencyContactRepository contactRepo, ActivityService activityService) {
        this.walkRepo = walkRepo;
        this.sosRepo = sosRepo;
        this.contactRepo = contactRepo;
        this.activityService = activityService;
    }

    @GetMapping("/active")
    public Map<String, Object> active() {
        User user = activityService.requireCurrentUser();
        Optional<SafeWalkSession> opt = walkRepo.findFirstByUserIdAndStatusOrderByStartedAtDesc(user.getId(), "ACTIVE");
        if (opt.isEmpty()) return Map.of("active", false);
        Map<String, Object> m = toMap(opt.get());
        m.put("active", true);
        return m;
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history() {
        User user = activityService.requireCurrentUser();
        return walkRepo.findByUserIdOrderByStartedAtDesc(user.getId()).stream().map(this::toMap).toList();
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        // Cancel any existing active session first
        walkRepo.findFirstByUserIdAndStatusOrderByStartedAtDesc(user.getId(), "ACTIVE")
                .ifPresent(existing -> {
                    existing.setStatus("CANCELLED");
                    existing.setCompletedAt(LocalDateTime.now());
                    walkRepo.save(existing);
                });

        int mins = intVal(body.get("expectedMinutes"), 20);
        if (mins < 1) mins = 1;
        if (mins > 360) mins = 360;

        SafeWalkSession s = new SafeWalkSession();
        s.setUser(user);
        s.setTitle(strOrDefault(body.get("title"), "Safe Walk Session"));
        s.setStartLocation(strOrDefault(body.get("startLocation"), "Current Location"));
        s.setDestination(strOrDefault(body.get("destination"), "Home"));
        s.setStartLat(dbl(body.get("startLat")));
        s.setStartLng(dbl(body.get("startLng")));
        s.setDestLat(dbl(body.get("destLat")));
        s.setDestLng(dbl(body.get("destLng")));
        s.setExpectedMinutes(mins);
        s.setStartedAt(LocalDateTime.now());
        s.setCheckInDeadline(LocalDateTime.now().plusMinutes(mins));
        s.setStatus("ACTIVE");
        s.setNotes(str(body.get("notes")));
        s = walkRepo.save(s);

        activityService.log(user, "SAFE_WALK", "SESSION_STARTED",
                "Started Safe Walk '" + s.getTitle() + "' (" + mins + " mins)", req.getRemoteAddr());
        return toMap(s);
    }

    @PostMapping("/{id}/extend")
    public Map<String, Object> extend(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        User user = activityService.requireCurrentUser();
        SafeWalkSession s = getOwned(id, user);
        int add = body != null ? intVal(body.get("minutes"), 10) : 10;
        s.setCheckInDeadline(s.getCheckInDeadline().plusMinutes(Math.max(1, add)));
        s.setExpectedMinutes(s.getExpectedMinutes() + Math.max(1, add));
        return toMap(walkRepo.save(s));
    }

    @PostMapping("/{id}/checkin")
    public Map<String, Object> checkIn(@PathVariable Long id, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        SafeWalkSession s = getOwned(id, user);
        s.setStatus("CHECKED_IN");
        s.setCompletedAt(LocalDateTime.now());
        s = walkRepo.save(s);
        activityService.log(user, "SAFE_WALK", "CHECKED_IN", "Completed Safe Walk safely: " + s.getTitle(), req.getRemoteAddr());
        return toMap(s);
    }

    @PostMapping("/{id}/cancel")
    public Map<String, Object> cancel(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        SafeWalkSession s = getOwned(id, user);
        s.setStatus("CANCELLED");
        s.setCompletedAt(LocalDateTime.now());
        return toMap(walkRepo.save(s));
    }

    @PostMapping("/{id}/trigger-overdue")
    public Map<String, Object> triggerOverdue(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        SafeWalkSession s = getOwned(id, user);
        if ("ACTIVE".equals(s.getStatus())) {
            escalateOverdueSession(s);
        }
        return toMap(s);
    }

    // Background scheduler: every 30s auto-escalate missed Safe Walk check-ins into SOS alerts!
    @Scheduled(fixedDelayString = "${raksha.safewalk.check-interval-ms:30000}")
    public void scanOverdueSessions() {
        List<SafeWalkSession> overdue = walkRepo.findByStatusAndCheckInDeadlineBefore("ACTIVE", LocalDateTime.now());
        for (SafeWalkSession s : overdue) {
            escalateOverdueSession(s);
        }
    }

    private void escalateOverdueSession(SafeWalkSession s) {
        s.setStatus("OVERDUE_ALERTED");
        s.setGuardianNotified(true);
        s.setCompletedAt(LocalDateTime.now());
        walkRepo.save(s);

        User u = s.getUser();
        long contactsCount = u != null ? contactRepo.countByUserId(u.getId()) : 0;
        String code = "RAK-" + Year.now().getValue() + "-" + (1000 + sosRepo.count() + 1);

        SosAlert alert = new SosAlert();
        alert.setUser(u);
        alert.setAlertCode(code);
        alert.setSeverity("HIGH");
        alert.setTriggerType("MISSED_CHECKIN");
        alert.setStatus("ACTIVE");
        alert.setLatitude(s.getStartLat());
        alert.setLongitude(s.getStartLng());
        alert.setAddressSnapshot(s.getDestination() != null ? "En route to: " + s.getDestination() : "Unknown location");
        alert.setMessage("Auto-triggered: Missed Safe Walk check-in for '" + s.getTitle() + "'.");
        alert.setContactsNotified((int) contactsCount);
        sosRepo.save(alert);

        activityService.log(u, "SAFE_WALK", "OVERDUE_AUTO_SOS",
                "Missed check-in triggered SOS " + code + " for '" + s.getTitle() + "'", "scheduler");
        log.warn("Auto-escalated overdue Safe Walk {} -> SOS {}", s.getId(), code);
    }

    private SafeWalkSession getOwned(Long id, User user) {
        SafeWalkSession s = walkRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Safe Walk session not found."));
        if (!s.getUser().getId().equals(user.getId()) && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException("Access denied.");
        }
        return s;
    }

    private Map<String, Object> toMap(SafeWalkSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("title", s.getTitle());
        m.put("startLocation", s.getStartLocation());
        m.put("destination", s.getDestination());
        m.put("startLat", s.getStartLat());
        m.put("startLng", s.getStartLng());
        m.put("destLat", s.getDestLat());
        m.put("destLng", s.getDestLng());
        m.put("expectedMinutes", s.getExpectedMinutes());
        m.put("checkInDeadline", s.getCheckInDeadline());
        m.put("status", s.getStatus());
        m.put("guardianNotified", s.isGuardianNotified());
        m.put("startedAt", s.getStartedAt());
        m.put("completedAt", s.getCompletedAt());
        m.put("notes", s.getNotes());
        return m;
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private String strOrDefault(Object o, String d) { String s = str(o); return s.isBlank() ? d : s; }
    private Double dbl(Object o) { try { return o == null ? null : Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return null; } }
    private int intVal(Object o, int d) { try { return o == null ? d : Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return d; } }
}
