package com.raksha.controller;

import com.raksha.entity.EmergencyContact;
import com.raksha.entity.LocationBreadcrumb;
import com.raksha.entity.SosAlert;
import com.raksha.entity.User;
import com.raksha.repository.EmergencyContactRepository;
import com.raksha.repository.LocationBreadcrumbRepository;
import com.raksha.repository.SosAlertRepository;
import com.raksha.service.ActivityService;
import com.raksha.service.MailNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;

@RestController
@RequestMapping("/api")
@Transactional
public class SosController {

    private final SosAlertRepository sosRepo;
    private final EmergencyContactRepository contactRepo;
    private final LocationBreadcrumbRepository breadcrumbRepo;
    private final ActivityService activityService;
    private final MailNotificationService mailService;

    public SosController(SosAlertRepository sosRepo, EmergencyContactRepository contactRepo,
                         LocationBreadcrumbRepository breadcrumbRepo, ActivityService activityService,
                         MailNotificationService mailService) {
        this.sosRepo = sosRepo;
        this.contactRepo = contactRepo;
        this.breadcrumbRepo = breadcrumbRepo;
        this.activityService = activityService;
        this.mailService = mailService;
    }

    @PostMapping("/sos")
    public Map<String, Object> triggerSos(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        Optional<User> optUser = activityService.getCurrentUser();
        User user = optUser.orElse(null);

        Double lat = dbl(body.get("latitude"));
        Double lng = dbl(body.get("longitude"));
        String severity = strOrDefault(body.get("severity"), "CRITICAL").toUpperCase();
        String triggerType = strOrDefault(body.get("triggerType"), "MANUAL_SOS").toUpperCase();
        String message = strOrDefault(body.get("message"), "I need immediate help! Please track my live location.");
        String address = str(body.get("addressSnapshot"));
        Integer battery = body.get("batteryLevel") != null ? intVal(body.get("batteryLevel")) : null;

        String code = "RAK-" + Year.now().getValue() + "-" + (1000 + sosRepo.count() + 1);

        List<EmergencyContact> contacts = user != null
                ? contactRepo.findByUserIdOrderByIsPrimaryDescPriorityOrderAscCreatedAtAsc(user.getId())
                : List.of();

        SosAlert alert = new SosAlert();
        alert.setUser(user);
        alert.setAlertCode(code);
        alert.setSeverity(severity);
        alert.setTriggerType(triggerType);
        alert.setStatus("ACTIVE");
        alert.setLatitude(lat);
        alert.setLongitude(lng);
        alert.setAddressSnapshot(address.isBlank() ? (lat != null && lng != null ? String.format("%.4f, %.4f", lat, lng) : "GPS Pending") : address);
        alert.setMessage(message);
        alert.setBatteryLevel(battery);
        alert.setContactsNotified(contacts.size());

        List<String> emailTargets = contacts.stream()
                .filter(c -> c.isNotifyEmail() && c.getEmail() != null && c.getEmail().contains("@"))
                .map(EmergencyContact::getEmail)
                .toList();

        boolean emailSent = mailService.sendSosEmails(alert, emailTargets, user != null ? user.getFullName() : "Raksha Guest User");
        alert.setEmailDispatched(emailSent);
        alert = sosRepo.save(alert);

        if (lat != null && lng != null) {
            LocationBreadcrumb b = new LocationBreadcrumb();
            b.setUser(user);
            b.setAlert(alert);
            b.setLatitude(lat);
            b.setLongitude(lng);
            b.setLabel("SOS Triggered (" + severity + ")");
            breadcrumbRepo.save(b);
        }

        activityService.log(user, "SOS", "ALERT_TRIGGERED",
                "Alert " + code + " [" + severity + "] triggered via " + triggerType, req.getRemoteAddr());

        String mapsUrl = (lat != null && lng != null)
                ? "https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng
                : "https://www.google.com/maps";
        String waText = URLEncoder.encode(
                "🚨 RAKSHA SOS ALERT (" + code + ")\nSeverity: " + severity + "\n" + message + "\nLive Location: " + mapsUrl,
                StandardCharsets.UTF_8);

        List<Map<String, String>> whatsappLinks = contacts.stream()
                .filter(c -> c.getPhone() != null && !c.getPhone().isBlank())
                .map(c -> {
                    String digits = c.getPhone().replaceAll("[^0-9]", "");
                    if (digits.length() == 10) digits = "91" + digits;
                    return Map.of("name", c.getName(), "phone", c.getPhone(), "url", "https://wa.me/" + digits + "?text=" + waText);
                }).toList();

        Map<String, Object> resp = toAlertMap(alert, false);
        resp.put("mapsUrl", mapsUrl);
        resp.put("whatsappShareUrl", "https://wa.me/?text=" + waText);
        resp.put("whatsappLinks", whatsappLinks);
        return resp;
    }

    @GetMapping("/sos/my")
    public List<Map<String, Object>> myAlerts() {
        User user = activityService.requireCurrentUser();
        return sosRepo.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(a -> toAlertMap(a, true)).toList();
    }

    @GetMapping("/sos/{id}")
    public Map<String, Object> getAlert(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        SosAlert alert = sosRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        boolean isOwner = alert.getUser() != null && alert.getUser().getId().equals(user.getId());
        if (!isOwner && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException("Access denied to this alert.");
        }
        return toAlertMap(alert, true);
    }

    @PostMapping("/sos/{id}/breadcrumb")
    public Map<String, Object> addBreadcrumb(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        User user = activityService.requireCurrentUser();
        SosAlert alert = sosRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        Double lat = dbl(body.get("latitude"));
        Double lng = dbl(body.get("longitude"));
        if (lat == null || lng == null) throw new IllegalArgumentException("Latitude and longitude are required.");

        LocationBreadcrumb b = new LocationBreadcrumb();
        b.setUser(user);
        b.setAlert(alert);
        b.setLatitude(lat);
        b.setLongitude(lng);
        b.setAccuracyMeters(dbl(body.get("accuracyMeters")));
        b.setSpeedKmh(dbl(body.get("speedKmh")));
        b.setLabel(strOrDefault(body.get("label"), "Live Tracking Point"));
        b = breadcrumbRepo.save(b);

        alert.setLatitude(lat);
        alert.setLongitude(lng);
        sosRepo.save(alert);

        return Map.of("id", b.getId(), "latitude", b.getLatitude(), "longitude", b.getLongitude(), "recordedAt", b.getRecordedAt());
    }

    @PatchMapping("/sos/{id}/resolve")
    public Map<String, Object> resolve(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        SosAlert alert = sosRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        boolean isOwner = alert.getUser() != null && alert.getUser().getId().equals(user.getId());
        if (!isOwner && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException("Access denied.");
        }
        String status = body != null ? strOrDefault(body.get("status"), "RESOLVED").toUpperCase() : "RESOLVED";
        String note = body != null ? strOrDefault(body.get("resolutionNote"), "Marked safe by user.") : "Marked safe by user.";
        alert.setStatus(status);
        alert.setResolutionNote(note);
        alert.setResolvedAt(LocalDateTime.now());
        alert = sosRepo.save(alert);

        activityService.log(user, "SOS", "ALERT_RESOLVED", "Alert " + alert.getAlertCode() + " marked " + status, req.getRemoteAddr());
        return toAlertMap(alert, true);
    }

    @PostMapping("/location/ping")
    public Map<String, Object> pingLocation(@RequestBody Map<String, Object> body) {
        User user = activityService.requireCurrentUser();
        Double lat = dbl(body.get("latitude"));
        Double lng = dbl(body.get("longitude"));
        if (lat == null || lng == null) throw new IllegalArgumentException("Latitude and longitude required.");

        LocationBreadcrumb b = new LocationBreadcrumb();
        b.setUser(user);
        b.setLatitude(lat);
        b.setLongitude(lng);
        b.setAccuracyMeters(dbl(body.get("accuracyMeters")));
        b.setSpeedKmh(dbl(body.get("speedKmh")));
        b.setLabel(strOrDefault(body.get("label"), "Manual Check-in Ping"));
        b = breadcrumbRepo.save(b);

        return Map.of("id", b.getId(), "latitude", b.getLatitude(), "longitude", b.getLongitude(),
                "label", b.getLabel(), "recordedAt", b.getRecordedAt());
    }

    @GetMapping("/location/history")
    public List<Map<String, Object>> locationHistory() {
        User user = activityService.requireCurrentUser();
        return breadcrumbRepo.findTop50ByUserIdOrderByRecordedAtDesc(user.getId()).stream().map(b -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("latitude", b.getLatitude());
            m.put("longitude", b.getLongitude());
            m.put("accuracyMeters", b.getAccuracyMeters());
            m.put("speedKmh", b.getSpeedKmh());
            m.put("label", b.getLabel());
            m.put("recordedAt", b.getRecordedAt());
            m.put("alertCode", b.getAlert() != null ? b.getAlert().getAlertCode() : null);
            return m;
        }).toList();
    }

    public Map<String, Object> toAlertMap(SosAlert a, boolean includeTrail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("alertCode", a.getAlertCode());
        m.put("userName", a.getUser() != null ? a.getUser().getFullName() : "Guest User");
        m.put("userEmail", a.getUser() != null ? a.getUser().getEmail() : "");
        m.put("severity", a.getSeverity());
        m.put("triggerType", a.getTriggerType());
        m.put("status", a.getStatus());
        m.put("latitude", a.getLatitude());
        m.put("longitude", a.getLongitude());
        m.put("addressSnapshot", a.getAddressSnapshot());
        m.put("message", a.getMessage());
        m.put("batteryLevel", a.getBatteryLevel());
        m.put("contactsNotified", a.getContactsNotified());
        m.put("emailDispatched", a.isEmailDispatched());
        m.put("createdAt", a.getCreatedAt());
        m.put("resolvedAt", a.getResolvedAt());
        m.put("resolutionNote", a.getResolutionNote());
        if (includeTrail) {
            m.put("breadcrumbs", breadcrumbRepo.findByAlertIdOrderByRecordedAtAsc(a.getId()).stream().map(b -> Map.of(
                "lat", b.getLatitude(),
                "lng", b.getLongitude(),
                "label", b.getLabel() == null ? "Track" : b.getLabel(),
                "recordedAt", b.getRecordedAt()
            )).toList());
        }
        return m;
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private String strOrDefault(Object o, String d) { String s = str(o); return s.isBlank() ? d : s; }
    private Double dbl(Object o) { try { return o == null ? null : Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return null; } }
    private Integer intVal(Object o) { try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return null; } }
}
