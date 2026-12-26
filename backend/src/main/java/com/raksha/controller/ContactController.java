package com.raksha.controller;

import com.raksha.entity.EmergencyContact;
import com.raksha.entity.User;
import com.raksha.repository.EmergencyContactRepository;
import com.raksha.service.ActivityService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final EmergencyContactRepository contactRepo;
    private final ActivityService activityService;

    public ContactController(EmergencyContactRepository contactRepo, ActivityService activityService) {
        this.contactRepo = contactRepo;
        this.activityService = activityService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        User user = activityService.requireCurrentUser();
        return contactRepo.findByUserIdOrderByIsPrimaryDescPriorityOrderAscCreatedAtAsc(user.getId())
                .stream().map(this::toMap).toList();
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        String name = str(body.get("name"));
        String phone = str(body.get("phone"));
        if (name.isBlank() || phone.isBlank()) {
            throw new IllegalArgumentException("Contact name and phone number are required.");
        }

        List<EmergencyContact> existing = contactRepo.findByUserIdOrderByIsPrimaryDescPriorityOrderAscCreatedAtAsc(user.getId());
        boolean makePrimary = bool(body.get("isPrimary"), existing.isEmpty());

        if (makePrimary) {
            existing.forEach(c -> { c.setPrimary(false); contactRepo.save(c); });
        }

        EmergencyContact c = new EmergencyContact();
        c.setUser(user);
        c.setName(name);
        c.setRelationship(strOrDefault(body.get("relationship"), "Guardian"));
        c.setPhone(phone);
        c.setEmail(str(body.get("email")));
        c.setPriorityOrder(existing.size() + 1);
        c.setNotifySms(bool(body.get("notifySms"), true));
        c.setNotifyWhatsapp(bool(body.get("notifyWhatsapp"), true));
        c.setNotifyEmail(bool(body.get("notifyEmail"), !c.getEmail().isBlank()));
        c.setPrimary(makePrimary);
        c = contactRepo.save(c);

        activityService.log(user, "CONTACT", "CONTACT_ADDED", "Added guardian: " + c.getName(), req.getRemoteAddr());
        return toMap(c);
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        User user = activityService.requireCurrentUser();
        EmergencyContact c = contactRepo.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Contact not found."));
        if (body.containsKey("name") && !str(body.get("name")).isBlank()) c.setName(str(body.get("name")));
        if (body.containsKey("relationship")) c.setRelationship(strOrDefault(body.get("relationship"), "Guardian"));
        if (body.containsKey("phone") && !str(body.get("phone")).isBlank()) c.setPhone(str(body.get("phone")));
        if (body.containsKey("email")) c.setEmail(str(body.get("email")));
        if (body.containsKey("notifySms")) c.setNotifySms(bool(body.get("notifySms"), true));
        if (body.containsKey("notifyWhatsapp")) c.setNotifyWhatsapp(bool(body.get("notifyWhatsapp"), true));
        if (body.containsKey("notifyEmail")) c.setNotifyEmail(bool(body.get("notifyEmail"), false));
        return toMap(contactRepo.save(c));
    }

    @PatchMapping("/{id}/primary")
    public Map<String, Object> setPrimary(@PathVariable Long id) {
        User user = activityService.requireCurrentUser();
        List<EmergencyContact> all = contactRepo.findByUserIdOrderByIsPrimaryDescPriorityOrderAscCreatedAtAsc(user.getId());
        EmergencyContact target = all.stream().filter(c -> c.getId().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Contact not found."));
        all.forEach(c -> c.setPrimary(c.getId().equals(id)));
        contactRepo.saveAll(all);
        return toMap(target);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        User user = activityService.requireCurrentUser();
        EmergencyContact c = contactRepo.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Contact not found."));
        contactRepo.delete(c);
        activityService.log(user, "CONTACT", "CONTACT_DELETED", "Removed guardian: " + c.getName(), req.getRemoteAddr());
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    private Map<String, Object> toMap(EmergencyContact c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("relationship", c.getRelationship());
        m.put("phone", c.getPhone());
        m.put("email", c.getEmail() == null ? "" : c.getEmail());
        m.put("priorityOrder", c.getPriorityOrder());
        m.put("notifySms", c.isNotifySms());
        m.put("notifyEmail", c.isNotifyEmail());
        m.put("notifyWhatsapp", c.isNotifyWhatsapp());
        m.put("isPrimary", c.isPrimary());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private String strOrDefault(Object o, String d) { String s = str(o); return s.isBlank() ? d : s; }
    private boolean bool(Object o, boolean d) { return o == null ? d : Boolean.parseBoolean(String.valueOf(o)); }
}
