package com.raksha.controller;

import com.raksha.entity.*;
import com.raksha.repository.*;
import com.raksha.service.ActivityService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class DashboardAdminController {

    private final UserRepository userRepo;
    private final EmergencyContactRepository contactRepo;
    private final SosAlertRepository sosRepo;
    private final LocationBreadcrumbRepository breadcrumbRepo;
    private final SafeWalkSessionRepository walkRepo;
    private final SafetyReportRepository reportRepo;
    private final ReportVoteRepository voteRepo;
    private final SafetyZoneRepository zoneRepo;
    private final EmergencyPlaceRepository placeRepo;
    private final HelplineRepository helplineRepo;
    private final ActivityLogRepository logRepo;
    private final ActivityService activityService;

    public DashboardAdminController(
            UserRepository userRepo, EmergencyContactRepository contactRepo,
            SosAlertRepository sosRepo, LocationBreadcrumbRepository breadcrumbRepo,
            SafeWalkSessionRepository walkRepo, SafetyReportRepository reportRepo,
            ReportVoteRepository voteRepo, SafetyZoneRepository zoneRepo,
            EmergencyPlaceRepository placeRepo, HelplineRepository helplineRepo,
            ActivityLogRepository logRepo, ActivityService activityService) {
        this.userRepo = userRepo;
        this.contactRepo = contactRepo;
        this.sosRepo = sosRepo;
        this.breadcrumbRepo = breadcrumbRepo;
        this.walkRepo = walkRepo;
        this.reportRepo = reportRepo;
        this.voteRepo = voteRepo;
        this.zoneRepo = zoneRepo;
        this.placeRepo = placeRepo;
        this.helplineRepo = helplineRepo;
        this.logRepo = logRepo;
        this.activityService = activityService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        long totalRecords = userRepo.count() + contactRepo.count() + sosRepo.count() +
                breadcrumbRepo.count() + walkRepo.count() + reportRepo.count() +
                voteRepo.count() + zoneRepo.count() + placeRepo.count() +
                helplineRepo.count() + logRepo.count();
        return Map.of(
            "status", "online",
            "service", "Raksha Java Spring Boot API",
            "database", "Connected (11 tables)",
            "totalRecords", totalRecords,
            "timestamp", LocalDateTime.now()
        );
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> userSummary() {
        User user = activityService.requireCurrentUser();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("contacts", contactRepo.countByUserId(user.getId()));
        m.put("totalAlerts", sosRepo.countByUserId(user.getId()));
        m.put("activeAlerts", sosRepo.countByUserIdAndStatus(user.getId(), "ACTIVE"));
        m.put("safeWalks", walkRepo.countByUserId(user.getId()));
        m.put("reports", reportRepo.countByUserId(user.getId()));
        m.put("breadcrumbs", breadcrumbRepo.countByUserId(user.getId()));
        m.put("hasActiveSafeWalk", walkRepo.findFirstByUserIdAndStatusOrderByStartedAtDesc(user.getId(), "ACTIVE").isPresent());
        m.put("emergencyPlacesCount", placeRepo.count());
        m.put("helplinesCount", helplineRepo.count());
        m.put("city", user.getCity());
        return m;
    }

    @GetMapping("/admin/analytics")
    public Map<String, Object> adminAnalytics() {
        List<SosAlert> allAlerts = sosRepo.findAll();
        List<SafetyReport> allReports = reportRepo.findAll();
        List<SafetyZone> allZones = zoneRepo.findAll();

        Map<String, Long> tableCounts = new LinkedHashMap<>();
        tableCounts.put("users", userRepo.count());
        tableCounts.put("emergency_contacts", contactRepo.count());
        tableCounts.put("sos_alerts", sosRepo.count());
        tableCounts.put("location_breadcrumbs", breadcrumbRepo.count());
        tableCounts.put("safe_walk_sessions", walkRepo.count());
        tableCounts.put("safety_reports", reportRepo.count());
        tableCounts.put("report_votes", voteRepo.count());
        tableCounts.put("safety_zones", zoneRepo.count());
        tableCounts.put("emergency_places", placeRepo.count());
        tableCounts.put("helplines", helplineRepo.count());
        tableCounts.put("activity_logs", logRepo.count());

        Map<String, Long> alertsByStatus = allAlerts.stream()
                .collect(Collectors.groupingBy(SosAlert::getStatus, Collectors.counting()));
        Map<String, Long> reportsByCategory = allReports.stream()
                .collect(Collectors.groupingBy(SafetyReport::getCategory, Collectors.counting()));

        Map<String, Double> avgScoreByCity = allZones.stream()
                .collect(Collectors.groupingBy(SafetyZone::getCity, Collectors.averagingInt(SafetyZone::getSafetyScore)));
        Map<String, Integer> roundedCityScores = new LinkedHashMap<>();
        avgScoreByCity.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(e -> roundedCityScores.put(e.getKey(), (int) Math.round(e.getValue())));

        // 7-day trend
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd");
        List<String> trendLabels = new ArrayList<>();
        List<Long> trendAlerts = new ArrayList<>();
        List<Long> trendReports = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            trendLabels.add(day.format(fmt));
            trendAlerts.add(allAlerts.stream().filter(a -> a.getCreatedAt().toLocalDate().equals(day)).count());
            trendReports.add(allReports.stream().filter(r -> r.getCreatedAt().toLocalDate().equals(day)).count());
        }

        long totalRecords = tableCounts.values().stream().mapToLong(Long::longValue).sum();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("totalRecords", totalRecords);
        resp.put("activeAlerts", sosRepo.countByStatus("ACTIVE") + sosRepo.countByStatus("RESPONDING"));
        resp.put("openReports", reportRepo.countByStatus("OPEN"));
        resp.put("activeSafeWalks", walkRepo.countByStatus("ACTIVE"));
        resp.put("tableCounts", tableCounts);
        resp.put("alertsByStatus", alertsByStatus);
        resp.put("reportsByCategory", reportsByCategory);
        resp.put("citySafetyScores", roundedCityScores);
        resp.put("trend", Map.of("labels", trendLabels, "alerts", trendAlerts, "reports", trendReports));
        return resp;
    }

    @GetMapping("/admin/users")
    public List<Map<String, Object>> adminUsers() {
        return userRepo.findAllByOrderByCreatedAtDesc().stream().map(u -> {
            Map<String, Object> m = AuthController.toUserMap(u);
            m.put("contactsCount", contactRepo.countByUserId(u.getId()));
            m.put("alertsCount", sosRepo.countByUserId(u.getId()));
            m.put("reportsCount", reportRepo.countByUserId(u.getId()));
            return m;
        }).toList();
    }

    @PatchMapping("/admin/users/{id}/role")
    @Transactional
    public Map<String, Object> changeRole(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest req) {
        User admin = activityService.requireCurrentUser();
        User u = userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found."));
        String role = body.getOrDefault("role", "USER").toUpperCase();
        if (!role.equals("USER") && !role.equals("ADMIN")) throw new IllegalArgumentException("Invalid role.");
        u.setRole(role);
        userRepo.save(u);
        activityService.log(admin, "ADMIN", "ROLE_UPDATED", "Set " + u.getEmail() + " role to " + role, req.getRemoteAddr());
        return AuthController.toUserMap(u);
    }

    @GetMapping("/admin/alerts")
    public List<Map<String, Object>> adminAlerts() {
        return sosRepo.findAllByOrderByCreatedAtDesc().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("alertCode", a.getAlertCode());
            m.put("userName", a.getUser() != null ? a.getUser().getFullName() : "Guest User");
            m.put("severity", a.getSeverity());
            m.put("triggerType", a.getTriggerType());
            m.put("status", a.getStatus());
            m.put("addressSnapshot", a.getAddressSnapshot());
            m.put("message", a.getMessage());
            m.put("contactsNotified", a.getContactsNotified());
            m.put("createdAt", a.getCreatedAt());
            m.put("resolutionNote", a.getResolutionNote());
            return m;
        }).toList();
    }

    @PatchMapping("/admin/alerts/{id}/status")
    @Transactional
    public Map<String, Object> updateAlertStatus(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest req) {
        User admin = activityService.requireCurrentUser();
        SosAlert a = sosRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        String status = body.getOrDefault("status", "RESPONDING").toUpperCase();
        a.setStatus(status);
        if (body.containsKey("resolutionNote")) a.setResolutionNote(body.get("resolutionNote"));
        if ("RESOLVED".equals(status) || "FALSE_ALARM".equals(status)) a.setResolvedAt(LocalDateTime.now());
        sosRepo.save(a);
        activityService.log(admin, "ADMIN", "ALERT_MODERATED", "Alert " + a.getAlertCode() + " -> " + status, req.getRemoteAddr());
        return Map.of("id", a.getId(), "status", a.getStatus());
    }

    @PatchMapping("/admin/reports/{id}/status")
    @Transactional
    public Map<String, Object> updateReportStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        SafetyReport r = reportRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Report not found."));
        if (body.containsKey("status")) r.setStatus(String.valueOf(body.get("status")).toUpperCase());
        if (body.containsKey("verified")) r.setVerified(Boolean.parseBoolean(String.valueOf(body.get("verified"))));
        reportRepo.save(r);
        return Map.of("id", r.getId(), "status", r.getStatus(), "verified", r.isVerified());
    }

    @PostMapping("/admin/places")
    @Transactional
    public EmergencyPlace addPlace(@RequestBody EmergencyPlace place, HttpServletRequest req) {
        User admin = activityService.requireCurrentUser();
        if (place.getName() == null || place.getName().isBlank() || place.getCity() == null || place.getCity().isBlank()) {
            throw new IllegalArgumentException("Place name and city are required.");
        }
        place.setVerified(true);
        EmergencyPlace saved = placeRepo.save(place);
        activityService.log(admin, "ADMIN", "PLACE_ADDED", "Added " + saved.getType() + ": " + saved.getName(), req.getRemoteAddr());
        return saved;
    }

    @DeleteMapping("/admin/places/{id}")
    @Transactional
    public Map<String, Object> deletePlace(@PathVariable Long id) {
        placeRepo.deleteById(id);
        return Map.of("deleted", true, "id", id);
    }

    @GetMapping("/admin/logs")
    public List<Map<String, Object>> adminLogs() {
        return logRepo.findTop100ByOrderByCreatedAtDesc().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("userName", l.getUser() != null ? l.getUser().getFullName() : "System");
            m.put("category", l.getCategory());
            m.put("action", l.getAction());
            m.put("details", l.getDetails());
            m.put("ipAddress", l.getIpAddress());
            m.put("createdAt", l.getCreatedAt());
            return m;
        }).toList();
    }
}
