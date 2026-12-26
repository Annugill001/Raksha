package com.raksha.controller;

import com.raksha.entity.User;
import com.raksha.repository.*;
import com.raksha.security.JwtUtil;
import com.raksha.service.ActivityService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Transactional
public class AuthController {

    private final UserRepository userRepo;
    private final EmergencyContactRepository contactRepo;
    private final SosAlertRepository sosRepo;
    private final SafeWalkSessionRepository walkRepo;
    private final SafetyReportRepository reportRepo;
    private final ActivityLogRepository logRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final ActivityService activityService;

    public AuthController(UserRepository userRepo, EmergencyContactRepository contactRepo,
                          SosAlertRepository sosRepo, SafeWalkSessionRepository walkRepo,
                          SafetyReportRepository reportRepo, ActivityLogRepository logRepo,
                          PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                          ActivityService activityService) {
        this.userRepo = userRepo;
        this.contactRepo = contactRepo;
        this.sosRepo = sosRepo;
        this.walkRepo = walkRepo;
        this.reportRepo = reportRepo;
        this.logRepo = logRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.activityService = activityService;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String fullName = str(body.get("fullName"));
        String email = str(body.get("email")).toLowerCase();
        String password = str(body.get("password"));
        String phone = str(body.get("phone"));
        String bloodGroup = str(body.get("bloodGroup"));
        String city = str(body.get("city"));

        if (fullName.length() < 2) throw new IllegalArgumentException("Full name must be at least 2 characters.");
        if (!email.contains("@") || !email.contains(".")) throw new IllegalArgumentException("Please enter a valid email address.");
        if (password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        if (userRepo.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone.isBlank() ? null : phone);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("USER");
        user.setBloodGroup(bloodGroup.isBlank() ? null : bloodGroup);
        user.setCity(city.isBlank() ? "New Delhi" : city);
        user.setLastLoginAt(LocalDateTime.now());
        user = userRepo.save(user);

        activityService.log(user, "AUTH", "USER_SIGNUP", "New account registered: " + user.getEmail(), req.getRemoteAddr());
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());

        return ResponseEntity.ok(Map.of(
            "token", token,
            "user", toUserMap(user)
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String email = str(body.get("email")).toLowerCase();
        String password = str(body.get("password"));

        User user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepo.save(user);

        activityService.log(user, "AUTH", "USER_LOGIN", "Signed in successfully.", req.getRemoteAddr());
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());

        return ResponseEntity.ok(Map.of(
            "token", token,
            "user", toUserMap(user)
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me() {
        User user = activityService.requireCurrentUser();
        Map<String, Object> resp = toUserMap(user);
        resp.put("stats", Map.of(
            "contacts", contactRepo.countByUserId(user.getId()),
            "alerts", sosRepo.countByUserId(user.getId()),
            "safeWalks", walkRepo.countByUserId(user.getId()),
            "reports", reportRepo.countByUserId(user.getId())
        ));
        resp.put("recentLogs", logRepo.findTop30ByUserIdOrderByCreatedAtDesc(user.getId()).stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("category", l.getCategory());
            m.put("action", l.getAction());
            m.put("details", l.getDetails());
            m.put("createdAt", l.getCreatedAt());
            return m;
        }).toList());
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        if (body.containsKey("fullName") && !str(body.get("fullName")).isBlank()) {
            user.setFullName(str(body.get("fullName")));
        }
        if (body.containsKey("phone")) user.setPhone(str(body.get("phone")));
        if (body.containsKey("bloodGroup")) user.setBloodGroup(str(body.get("bloodGroup")));
        if (body.containsKey("medicalNotes")) user.setMedicalNotes(str(body.get("medicalNotes")));
        if (body.containsKey("allergies")) user.setAllergies(str(body.get("allergies")));
        if (body.containsKey("homeAddress")) user.setHomeAddress(str(body.get("homeAddress")));
        if (body.containsKey("city") && !str(body.get("city")).isBlank()) user.setCity(str(body.get("city")));
        if (body.containsKey("emergencyPin")) user.setEmergencyPin(str(body.get("emergencyPin")));
        user = userRepo.save(user);
        activityService.log(user, "AUTH", "PROFILE_UPDATED", "Updated emergency medical profile.", req.getRemoteAddr());
        return ResponseEntity.ok(toUserMap(user));
    }

    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        String current = str(body.get("currentPassword"));
        String next = str(body.get("newPassword"));
        if (!passwordEncoder.matches(current, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (next.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters.");
        }
        user.setPasswordHash(passwordEncoder.encode(next));
        userRepo.save(user);
        activityService.log(user, "AUTH", "PASSWORD_CHANGED", "Account password updated.", req.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    public static Map<String, Object> toUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone() == null ? "" : u.getPhone());
        m.put("role", u.getRole());
        m.put("bloodGroup", u.getBloodGroup() == null ? "" : u.getBloodGroup());
        m.put("medicalNotes", u.getMedicalNotes() == null ? "" : u.getMedicalNotes());
        m.put("allergies", u.getAllergies() == null ? "" : u.getAllergies());
        m.put("homeAddress", u.getHomeAddress() == null ? "" : u.getHomeAddress());
        m.put("city", u.getCity() == null ? "New Delhi" : u.getCity());
        m.put("emergencyPin", u.getEmergencyPin() == null ? "" : u.getEmergencyPin());
        m.put("avatarInitials", u.getAvatarInitials());
        m.put("verified", u.isVerified());
        m.put("createdAt", u.getCreatedAt());
        m.put("lastLoginAt", u.getLastLoginAt());
        return m;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
