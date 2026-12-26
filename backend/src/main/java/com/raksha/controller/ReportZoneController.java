package com.raksha.controller;

import com.raksha.entity.*;
import com.raksha.repository.*;
import com.raksha.service.ActivityService;
import com.raksha.service.GeoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@Transactional
public class ReportZoneController {

    private final SafetyReportRepository reportRepo;
    private final ReportVoteRepository voteRepo;
    private final SafetyZoneRepository zoneRepo;
    private final EmergencyPlaceRepository placeRepo;
    private final ActivityService activityService;
    private final GeoService geoService;

    public ReportZoneController(SafetyReportRepository reportRepo, ReportVoteRepository voteRepo,
                                SafetyZoneRepository zoneRepo, EmergencyPlaceRepository placeRepo,
                                ActivityService activityService, GeoService geoService) {
        this.reportRepo = reportRepo;
        this.voteRepo = voteRepo;
        this.zoneRepo = zoneRepo;
        this.placeRepo = placeRepo;
        this.activityService = activityService;
        this.geoService = geoService;
    }

    @GetMapping("/reports")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReports(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q) {

        User current = activityService.getCurrentUser().orElse(null);
        Set<Long> votedIds = current == null ? Set.of() :
                voteRepo.findByUserId(current.getId()).stream().map(v -> v.getReport().getId()).collect(Collectors.toSet());

        return reportRepo.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> blank(city) || city.equalsIgnoreCase("ALL") || city.equalsIgnoreCase(r.getCity()))
                .filter(r -> blank(category) || category.equalsIgnoreCase("ALL") || category.equalsIgnoreCase(r.getCategory()))
                .filter(r -> blank(severity) || severity.equalsIgnoreCase("ALL") || severity.equalsIgnoreCase(r.getSeverity()))
                .filter(r -> blank(status) || status.equalsIgnoreCase("ALL") || status.equalsIgnoreCase(r.getStatus()))
                .filter(r -> blank(q) || matchesQuery(r, q.toLowerCase()))
                .map(r -> toReportMap(r, votedIds.contains(r.getId()), current))
                .toList();
    }

    @PostMapping("/reports")
    public Map<String, Object> createReport(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        String title = str(body.get("title"));
        String desc = str(body.get("description"));
        Double lat = dbl(body.get("latitude"));
        Double lng = dbl(body.get("longitude"));
        if (title.isBlank() || desc.isBlank()) throw new IllegalArgumentException("Title and description are required.");
        if (lat == null || lng == null) throw new IllegalArgumentException("Location coordinates are required.");

        SafetyReport r = new SafetyReport();
        r.setUser(user);
        r.setTitle(title);
        r.setCategory(strOrDefault(body.get("category"), "POOR_LIGHTING").toUpperCase());
        r.setSeverity(strOrDefault(body.get("severity"), "MEDIUM").toUpperCase());
        r.setDescription(desc);
        r.setAreaName(strOrDefault(body.get("areaName"), "Local Area"));
        r.setCity(strOrDefault(body.get("city"), user.getCity() == null ? "New Delhi" : user.getCity()));
        r.setLatitude(lat);
        r.setLongitude(lng);
        r.setStatus("SAFE_SPOT".equals(r.getCategory()) ? "RESOLVED" : "OPEN");
        r = reportRepo.save(r);

        // Update closest safety zone report count & score dynamically
        updateNearbyZone(r);

        activityService.log(user, "REPORT", "REPORT_SUBMITTED",
                "Submitted " + r.getCategory() + " report in " + r.getCity() + ": " + r.getTitle(), req.getRemoteAddr());
        return toReportMap(r, false, user);
    }

    @PostMapping("/reports/{id}/upvote")
    @Transactional
    public Map<String, Object> toggleUpvote(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        SafetyReport r = reportRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Report not found."));
        Optional<ReportVote> existing = voteRepo.findByReportIdAndUserId(id, user.getId());
        boolean voted;
        if (existing.isPresent()) {
            voteRepo.delete(existing.get());
            r.setUpvotes(Math.max(0, r.getUpvotes() - 1));
            voted = false;
        } else {
            ReportVote v = new ReportVote();
            v.setReport(r);
            v.setUser(user);
            voteRepo.save(v);
            r.setUpvotes(r.getUpvotes() + 1);
            voted = true;
        }
        reportRepo.save(r);
        return Map.of("id", r.getId(), "upvotes", r.getUpvotes(), "voted", voted);
    }

    @DeleteMapping("/reports/{id}")
    @Transactional
    public Map<String, Object> deleteReport(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        SafetyReport r = reportRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Report not found."));
        boolean owner = r.getUser() != null && r.getUser().getId().equals(user.getId());
        if (!owner && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException("You can only delete your own reports.");
        }
        voteRepo.deleteByReportId(id);
        reportRepo.delete(r);
        return Map.of("deleted", true, "id", id);
    }

    @GetMapping("/zones")
    public List<SafetyZone> listZones(@RequestParam(required = false) String city) {
        if (!blank(city) && !"ALL".equalsIgnoreCase(city)) {
            return zoneRepo.findByCityIgnoreCase(city);
        }
        return zoneRepo.findAllByOrderBySafetyScoreAsc();
    }

    @GetMapping("/zones/score")
    public Map<String, Object> calculateScore(@RequestParam double lat, @RequestParam double lng) {
        List<SafetyZone> zones = zoneRepo.findAll();
        SafetyZone nearestZone = null;
        double minZoneDist = Double.MAX_VALUE;
        for (SafetyZone z : zones) {
            double d = geoService.distanceKm(lat, lng, z.getCenterLat(), z.getCenterLng());
            if (d < minZoneDist) { minZoneDist = d; nearestZone = z; }
        }

        int baseScore = (nearestZone != null && minZoneDist <= 15.0) ? nearestZone.getSafetyScore() : 78;

        long nearbyReports = reportRepo.findAll().stream()
                .filter(r -> !"SAFE_SPOT".equals(r.getCategory()) && !"RESOLVED".equals(r.getStatus()))
                .filter(r -> geoService.distanceKm(lat, lng, r.getLatitude(), r.getLongitude()) <= 3.0)
                .count();
        long nearbySafeSpots = reportRepo.findAll().stream()
                .filter(r -> "SAFE_SPOT".equals(r.getCategory()))
                .filter(r -> geoService.distanceKm(lat, lng, r.getLatitude(), r.getLongitude()) <= 3.0)
                .count();

        EmergencyPlace nearestPolice = placeRepo.findAll().stream()
                .filter(p -> "POLICE_STATION".equals(p.getType()) || "WOMEN_DESK".equals(p.getType()))
                .min(Comparator.comparingDouble(p -> geoService.distanceKm(lat, lng, p.getLatitude(), p.getLongitude())))
                .orElse(null);

        double policeDist = nearestPolice != null ? geoService.distanceKm(lat, lng, nearestPolice.getLatitude(), nearestPolice.getLongitude()) : 10.0;
        int policeBonus = policeDist <= 2.0 ? 5 : (policeDist <= 5.0 ? 2 : 0);

        int finalScore = Math.max(30, Math.min(98, baseScore - (int) Math.min(18, nearbyReports * 4) + (int) Math.min(8, nearbySafeSpots * 2) + policeBonus));
        String level = finalScore >= 82 ? "SAFE" : (finalScore >= 68 ? "MODERATE" : (finalScore >= 52 ? "CAUTION" : "HIGH_RISK"));
        String label = switch (level) {
            case "SAFE" -> "Secure Area";
            case "MODERATE" -> "Normal Vigilance";
            case "CAUTION" -> "Caution Zone";
            default -> "High Risk Area";
        };

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("score", finalScore);
        resp.put("riskLevel", level);
        resp.put("label", label);
        resp.put("nearbyOpenReports", nearbyReports);
        resp.put("nearbySafeSpots", nearbySafeSpots);
        resp.put("nearestZoneName", nearestZone != null ? nearestZone.getName() : "Monitored Sector");
        resp.put("nearestZoneCity", nearestZone != null ? nearestZone.getCity() : "");
        resp.put("lightingRating", nearestZone != null && minZoneDist <= 15.0 ? nearestZone.getLightingRating() : "Good");
        resp.put("patrolFrequency", nearestZone != null && minZoneDist <= 15.0 ? nearestZone.getPatrolFrequency() : "Moderate");
        resp.put("nearestPoliceDistanceKm", Math.round(policeDist * 100.0) / 100.0);
        return resp;
    }

    private void updateNearbyZone(SafetyReport r) {
        zoneRepo.findAll().stream()
                .filter(z -> geoService.distanceKm(r.getLatitude(), r.getLongitude(), z.getCenterLat(), z.getCenterLng()) <= 4.0)
                .min(Comparator.comparingDouble(z -> geoService.distanceKm(r.getLatitude(), r.getLongitude(), z.getCenterLat(), z.getCenterLng())))
                .ifPresent(z -> {
                    if ("SAFE_SPOT".equals(r.getCategory())) {
                        z.setSafetyScore(Math.min(98, z.getSafetyScore() + 2));
                    } else {
                        int penalty = "CRITICAL".equals(r.getSeverity()) ? 5 : ("HIGH".equals(r.getSeverity()) ? 3 : 2);
                        z.setSafetyScore(Math.max(30, z.getSafetyScore() - penalty));
                        z.setReportCount(z.getReportCount() + 1);
                    }
                    zoneRepo.save(z);
                });
    }

    private Map<String, Object> toReportMap(SafetyReport r, boolean voted, User current) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("title", r.getTitle());
        m.put("category", r.getCategory());
        m.put("severity", r.getSeverity());
        m.put("description", r.getDescription());
        m.put("areaName", r.getAreaName());
        m.put("city", r.getCity());
        m.put("latitude", r.getLatitude());
        m.put("longitude", r.getLongitude());
        m.put("upvotes", r.getUpvotes());
        m.put("voted", voted);
        m.put("verified", r.isVerified());
        m.put("status", r.getStatus());
        m.put("reporterName", r.getUser() != null ? r.getUser().getFullName() : "Community Member");
        m.put("canDelete", current != null && ((r.getUser() != null && r.getUser().getId().equals(current.getId())) || "ADMIN".equalsIgnoreCase(current.getRole())));
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    private boolean matchesQuery(SafetyReport r, String q) {
        return (r.getTitle() != null && r.getTitle().toLowerCase().contains(q))
                || (r.getDescription() != null && r.getDescription().toLowerCase().contains(q))
                || (r.getAreaName() != null && r.getAreaName().toLowerCase().contains(q))
                || (r.getCity() != null && r.getCity().toLowerCase().contains(q));
    }

    private boolean blank(String s) { return s == null || s.isBlank(); }
    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private String strOrDefault(Object o, String d) { String s = str(o); return s.isBlank() ? d : s; }
    private Double dbl(Object o) { try { return o == null ? null : Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return null; } }
}
