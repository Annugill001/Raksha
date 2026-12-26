package com.raksha.controller;

import com.raksha.entity.EmergencyPlace;
import com.raksha.entity.Helpline;
import com.raksha.repository.EmergencyPlaceRepository;
import com.raksha.repository.HelplineRepository;
import com.raksha.service.GeoService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class DirectoryController {

    private final EmergencyPlaceRepository placeRepo;
    private final HelplineRepository helplineRepo;
    private final GeoService geoService;

    public DirectoryController(EmergencyPlaceRepository placeRepo, HelplineRepository helplineRepo, GeoService geoService) {
        this.placeRepo = placeRepo;
        this.helplineRepo = helplineRepo;
        this.geoService = geoService;
    }

    @GetMapping("/helplines")
    public List<Helpline> helplines(@RequestParam(required = false) String category,
                                    @RequestParam(required = false) String q) {
        List<Helpline> list = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category))
                ? helplineRepo.findByCategoryIgnoreCaseOrderByPriorityOrderAsc(category)
                : helplineRepo.findAllByOrderByPriorityOrderAsc();
        if (q == null || q.isBlank()) return list;
        String ql = q.toLowerCase();
        return list.stream().filter(h ->
                h.getNumber().toLowerCase().contains(ql) ||
                h.getTitle().toLowerCase().contains(ql) ||
                (h.getDescription() != null && h.getDescription().toLowerCase().contains(ql))
        ).toList();
    }

    @GetMapping("/places")
    public List<Map<String, Object>> places(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean womenHelpdesk,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {

        List<EmergencyPlace> filtered = placeRepo.findAllByOrderByCityAscTypeAscNameAsc().stream()
                .filter(p -> blank(type) || "ALL".equalsIgnoreCase(type) || type.equalsIgnoreCase(p.getType()))
                .filter(p -> blank(city) || "ALL".equalsIgnoreCase(city) || city.equalsIgnoreCase(p.getCity()))
                .filter(p -> womenHelpdesk == null || !womenHelpdesk || p.isHasWomenHelpdesk())
                .filter(p -> blank(q) || matchesPlace(p, q.toLowerCase()))
                .toList();

        List<Map<String, Object>> out = new ArrayList<>(filtered.stream()
                .map(p -> toMap(p, lat != null && lng != null ? geoService.distanceKm(lat, lng, p.getLatitude(), p.getLongitude()) : null))
                .toList());

        if (lat != null && lng != null) {
            out.sort(Comparator.comparingDouble(m -> (Double) m.get("distanceKm")));
        }
        return out;
    }

    @GetMapping("/places/nearest")
    public List<Map<String, Object>> nearest(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "5") int limit) {

        return placeRepo.findAll().stream()
                .filter(p -> blank(type) || "ALL".equalsIgnoreCase(type) || type.equalsIgnoreCase(p.getType()))
                .map(p -> toMap(p, geoService.distanceKm(lat, lng, p.getLatitude(), p.getLongitude())))
                .sorted(Comparator.comparingDouble(m -> (Double) m.get("distanceKm")))
                .limit(Math.max(1, Math.min(50, limit)))
                .toList();
    }

    @GetMapping("/places/cities")
    public List<String> cities() {
        return placeRepo.findAll().stream()
                .map(EmergencyPlace::getCity)
                .distinct()
                .sorted()
                .toList();
    }

    private Map<String, Object> toMap(EmergencyPlace p, Double distanceKm) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("type", p.getType());
        m.put("city", p.getCity());
        m.put("state", p.getState());
        m.put("address", p.getAddress());
        m.put("phone", p.getPhone());
        m.put("alternatePhone", p.getAlternatePhone());
        m.put("latitude", p.getLatitude());
        m.put("longitude", p.getLongitude());
        m.put("open24x7", p.isOpen24x7());
        m.put("hasWomenHelpdesk", p.isHasWomenHelpdesk());
        m.put("verified", p.isVerified());
        m.put("rating", p.getRating());
        if (distanceKm != null) m.put("distanceKm", distanceKm);
        return m;
    }

    private boolean matchesPlace(EmergencyPlace p, String q) {
        return p.getName().toLowerCase().contains(q)
                || p.getCity().toLowerCase().contains(q)
                || (p.getAddress() != null && p.getAddress().toLowerCase().contains(q))
                || (p.getState() != null && p.getState().toLowerCase().contains(q));
    }

    private boolean blank(String s) { return s == null || s.isBlank(); }
}
