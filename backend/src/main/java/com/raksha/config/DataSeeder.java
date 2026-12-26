package com.raksha.config;

import com.raksha.entity.*;
import com.raksha.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepo;
    private final EmergencyContactRepository contactRepo;
    private final SosAlertRepository sosRepo;
    private final LocationBreadcrumbRepository breadcrumbRepo;
    private final SafeWalkSessionRepository safeWalkRepo;
    private final SafetyReportRepository reportRepo;
    private final SafetyZoneRepository zoneRepo;
    private final EmergencyPlaceRepository placeRepo;
    private final HelplineRepository helplineRepo;
    private final ActivityLogRepository activityRepo;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepo,
            EmergencyContactRepository contactRepo,
            SosAlertRepository sosRepo,
            LocationBreadcrumbRepository breadcrumbRepo,
            SafeWalkSessionRepository safeWalkRepo,
            SafetyReportRepository reportRepo,
            SafetyZoneRepository zoneRepo,
            EmergencyPlaceRepository placeRepo,
            HelplineRepository helplineRepo,
            ActivityLogRepository activityRepo,
            PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.contactRepo = contactRepo;
        this.sosRepo = sosRepo;
        this.breadcrumbRepo = breadcrumbRepo;
        this.safeWalkRepo = safeWalkRepo;
        this.reportRepo = reportRepo;
        this.zoneRepo = zoneRepo;
        this.placeRepo = placeRepo;
        this.helplineRepo = helplineRepo;
        this.activityRepo = activityRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (helplineRepo.count() == 0) seedHelplines();
        if (placeRepo.count() == 0) seedPlaces();
        if (zoneRepo.count() == 0) seedZones();
        if (userRepo.count() == 0) seedUsersAndPersonalData();
        log.info("Raksha DB Ready -> Users: {}, Places: {}, Helplines: {}, Zones: {}, Reports: {}, Alerts: {}",
                userRepo.count(), placeRepo.count(), helplineRepo.count(),
                zoneRepo.count(), reportRepo.count(), sosRepo.count());
    }

    private void seedHelplines() {
        helplineRepo.saveAll(List.of(
            helpline("112", "National Emergency", "NATIONAL", "Single pan-India emergency response for police, fire, and ambulance.", "All India", 1),
            helpline("1091", "Women Helpline", "WOMEN", "24x7 police women helpline for immediate safety assistance.", "All India", 2),
            helpline("181", "Women Safety Desk", "WOMEN", "Domestic abuse support, counseling, and One Stop Centre routing.", "All India", 3),
            helpline("100", "Police Control Room", "POLICE", "Direct connection to the nearest state police PCR dispatch desk.", "All India", 4),
            helpline("108", "Ambulance & Medical", "MEDICAL", "Free emergency ambulance and trauma dispatch service.", "All India", 5),
            helpline("102", "Maternal & Patient Ambulance", "MEDICAL", "Emergency hospital transport for pregnant women and infants.", "All India", 6),
            helpline("101", "Fire & Rescue", "DISASTER", "Fire brigade and urgent structural rescue operations.", "All India", 7),
            helpline("1098", "Childline India", "CHILD", "24-hour emergency helpline for children in distress or danger.", "All India", 8),
            helpline("1930", "Cyber Crime Helpline", "CYBER", "Report online fraud, harassment, impersonation, and stalking.", "All India", 9),
            helpline("139", "Railway Security & RPF", "RAILWAY", "Integrated rail safety, RPF assistance, and medical aid on trains.", "All India", 10),
            helpline("14416", "Tele-MANAS Mental Health", "MENTAL_HEALTH", "Free 24x7 government tele-mental health support and crisis line.", "All India", 11),
            helpline("14567", "Elder Line (Senior Citizens)", "SENIOR", "Legal, emotional, and safety support for senior citizens.", "All India", 12),
            helpline("1073", "Road Accident Emergency", "DISASTER", "National highway patrol and rapid accident response.", "All India", 13),
            helpline("1078", "NDMA Disaster Relief", "DISASTER", "National Disaster Management Authority emergency coordination.", "All India", 14),
            helpline("1090", "Women Powerline (UP)", "WOMEN", "Dedicated rapid women protection line across Uttar Pradesh.", "Uttar Pradesh", 15),
            helpline("7827170170", "NCW WhatsApp Helpline", "WOMEN", "National Commission for Women 24x7 emergency WhatsApp desk.", "All India", 16)
        ));
    }

    private Helpline helpline(String num, String title, String cat, String desc, String scope, int order) {
        Helpline h = new Helpline();
        h.setNumber(num);
        h.setTitle(title);
        h.setCategory(cat);
        h.setDescription(desc);
        h.setStateScope(scope);
        h.setAvailable24x7(true);
        h.setPriorityOrder(order);
        return h;
    }

    private void seedPlaces() {
        placeRepo.saveAll(List.of(
            // New Delhi NCR
            place("Connaught Place Police Station", "POLICE_STATION", "New Delhi", "Delhi", "Block G, Connaught Place, New Delhi 110001", "011-23415730", "100", 28.6328, 77.2197, true, true, 4.5),
            place("Parliament Street Police Station", "POLICE_STATION", "New Delhi", "Delhi", "Sansad Marg, New Delhi 110001", "011-23361001", "112", 28.6256, 77.2144, true, true, 4.4),
            place("Hauz Khas Police Station", "POLICE_STATION", "New Delhi", "Delhi", "Safdarjung Development Area, New Delhi 110016", "011-26563222", "100", 28.5494, 77.2001, true, true, 4.2),
            place("Saket All-Women Police Desk", "WOMEN_DESK", "New Delhi", "Delhi", "District Centre, Saket, New Delhi 110017", "011-29561091", "1091", 28.5245, 77.2066, true, true, 4.6),
            place("AIIMS Emergency Trauma Centre", "HOSPITAL", "New Delhi", "Delhi", "Sri Aurobindo Marg, Ansari Nagar, New Delhi 110029", "011-26588500", "108", 28.5672, 77.2100, true, true, 4.8),
            place("Safdarjung Hospital Casualty", "HOSPITAL", "New Delhi", "Delhi", "Ring Road, Safdarjung Enclave, New Delhi 110029", "011-26165060", "108", 28.5683, 77.2072, true, true, 4.4),
            place("Connaught Place Fire Station", "FIRE_STATION", "New Delhi", "Delhi", "Barakhamba Lane, New Delhi 110001", "011-23412222", "101", 28.6311, 77.2248, true, false, 4.5),
            place("Apollo 24x7 Pharmacy – CP", "PHARMACY_24X7", "New Delhi", "Delhi", "Inner Circle, Block B, Connaught Place", "011-41502424", "112", 28.6335, 77.2212, true, false, 4.6),
            place("Sakhi One Stop Shelter – Central", "SHELTER", "New Delhi", "Delhi", "LNJP Campus, Jawaharlal Nehru Marg, New Delhi", "011-23231810", "181", 28.6382, 77.2392, true, true, 4.5),

            // Mumbai
            place("Bandra Police Station", "POLICE_STATION", "Mumbai", "Maharashtra", "Hill Road, Bandra West, Mumbai 400050", "022-26423122", "100", 19.0544, 72.8305, true, true, 4.4),
            place("Colaba Police Station", "POLICE_STATION", "Mumbai", "Maharashtra", "Shahid Bhagat Singh Road, Colaba, Mumbai 400001", "022-22856817", "112", 18.9219, 72.8318, true, true, 4.5),
            place("Dadar Women Safety Cell", "WOMEN_DESK", "Mumbai", "Maharashtra", "Shivaji Park, Dadar West, Mumbai 400028", "022-24461091", "1091", 19.0268, 72.8397, true, true, 4.6),
            place("Lilavati Hospital Emergency", "HOSPITAL", "Mumbai", "Maharashtra", "A-791 Bandra Reclamation, Mumbai 400050", "022-26751000", "108", 19.0510, 72.8286, true, true, 4.7),
            place("KEM Hospital Casualty", "HOSPITAL", "Mumbai", "Maharashtra", "Acharya Donde Marg, Parel, Mumbai 400012", "022-24107000", "108", 19.0028, 72.8419, true, true, 4.5),

            // Bengaluru
            place("Indiranagar Police Station", "POLICE_STATION", "Bengaluru", "Karnataka", "12th Main Road, HAL 2nd Stage, Bengaluru 560038", "080-22942544", "100", 12.9719, 77.6412, true, true, 4.5),
            place("Koramangala Police Station", "POLICE_STATION", "Bengaluru", "Karnataka", "80 Feet Road, Koramangala 4th Block, Bengaluru", "080-22942560", "112", 12.9352, 77.6245, true, true, 4.3),
            place("Cubbon Park Vanitha Sahayavani", "WOMEN_DESK", "Bengaluru", "Karnataka", "Kasturba Road, Bengaluru 560001", "080-22943225", "1091", 12.9763, 77.5929, true, true, 4.7),
            place("Manipal Hospital Emergency", "HOSPITAL", "Bengaluru", "Karnataka", "98 HAL Old Airport Road, Bengaluru 560017", "080-25024444", "108", 12.9592, 77.6480, true, true, 4.7),
            place("Victoria Hospital Trauma Care", "HOSPITAL", "Bengaluru", "Karnataka", "Fort Road, KR Market, Bengaluru 560002", "080-26701150", "108", 12.9634, 77.5736, true, true, 4.3),

            // Hyderabad
            place("Banjara Hills Police Station", "POLICE_STATION", "Hyderabad", "Telangana", "Road No. 12, Banjara Hills, Hyderabad 500034", "040-27853506", "100", 17.4126, 78.4347, true, true, 4.5),
            place("SHE Teams Central Desk", "WOMEN_DESK", "Hyderabad", "Telangana", "Basheerbagh Police Commissionerate, Hyderabad", "040-27852412", "100", 17.4018, 78.4762, true, true, 4.8),
            place("Apollo Hospital Emergency – Jubilee", "HOSPITAL", "Hyderabad", "Telangana", "Film Nagar, Jubilee Hills, Hyderabad 500033", "040-23607777", "108", 17.4156, 78.4131, true, true, 4.7),

            // Pune
            place("Shivajinagar Police Station", "POLICE_STATION", "Pune", "Maharashtra", "JM Road, Shivajinagar, Pune 411005", "020-25536262", "100", 18.5308, 73.8475, true, true, 4.4),
            place("Ruby Hall Clinic Casualty", "HOSPITAL", "Pune", "Maharashtra", "40 Sassoon Road, Sangamvadi, Pune 411001", "020-66455100", "108", 18.5336, 73.8772, true, true, 4.6),

            // Jaipur
            place("MI Road Police Station", "POLICE_STATION", "Jaipur", "Rajasthan", "Mirza Ismail Road, Jaipur 302001", "0141-2372211", "100", 26.9154, 75.8065, true, true, 4.3),
            place("SMS Hospital Emergency", "HOSPITAL", "Jaipur", "Rajasthan", "JLN Marg, Ashok Nagar, Jaipur 302004", "0141-2518222", "108", 26.9045, 75.8154, true, true, 4.4),

            // Chandigarh
            place("Sector 17 Police Station", "POLICE_STATION", "Chandigarh", "Chandigarh", "Bank Square, Sector 17, Chandigarh 160017", "0172-2703117", "112", 30.7401, 76.7834, true, true, 4.6),
            place("PGIMER Emergency Block", "HOSPITAL", "Chandigarh", "Chandigarh", "Sector 12, Chandigarh 160012", "0172-2755555", "108", 30.7649, 76.7750, true, true, 4.8),

            // Kolkata
            place("Park Street Police Station", "POLICE_STATION", "Kolkata", "West Bengal", "89 Park Street, Kolkata 700016", "033-22296281", "100", 22.5515, 88.3531, true, true, 4.4),
            place("SSKM Trauma Centre", "HOSPITAL", "Kolkata", "West Bengal", "244 AJC Bose Road, Kolkata 700020", "033-22041100", "108", 22.5391, 88.3426, true, true, 4.5),

            // Chennai
            place("T. Nagar Police Station", "POLICE_STATION", "Chennai", "Tamil Nadu", "North Usman Road, T. Nagar, Chennai 600017", "044-23452500", "100", 13.0418, 80.2341, true, true, 4.5),
            place("Apollo Hospital – Greams Road", "HOSPITAL", "Chennai", "Tamil Nadu", "21 Greams Lane, Off Greams Road, Chennai 600006", "044-28290200", "108", 13.0633, 80.2518, true, true, 4.8),

            // Lucknow
            place("Hazratganj Women Police Station", "WOMEN_DESK", "Lucknow", "Uttar Pradesh", "MG Marg, Hazratganj, Lucknow 226001", "0522-2621090", "1090", 26.8505, 80.9462, true, true, 4.6),
            place("KGMU Trauma Centre", "HOSPITAL", "Lucknow", "Uttar Pradesh", "Chowk, Lucknow 226003", "0522-2258880", "108", 26.8689, 80.9163, true, true, 4.5)
        ));
    }

    private EmergencyPlace place(String name, String type, String city, String state, String addr,
                                 String phone, String altPhone, double lat, double lng,
                                 boolean open24x7, boolean womenDesk, double rating) {
        EmergencyPlace p = new EmergencyPlace();
        p.setName(name);
        p.setType(type);
        p.setCity(city);
        p.setState(state);
        p.setAddress(addr);
        p.setPhone(phone);
        p.setAlternatePhone(altPhone);
        p.setLatitude(lat);
        p.setLongitude(lng);
        p.setOpen24x7(open24x7);
        p.setHasWomenHelpdesk(womenDesk);
        p.setVerified(true);
        p.setRating(rating);
        return p;
    }

    private void seedZones() {
        zoneRepo.saveAll(List.of(
            zone("Connaught Place Inner Circle", "New Delhi", "COMMERCIAL", 28.6315, 77.2167, 850, 86, "Excellent", "High", 1, "Well-lit commercial hub with regular PCR patrol and CCTV coverage."),
            zone("Hauz Khas Village Stretch", "New Delhi", "MARKET", 28.5535, 77.1942, 750, 62, "Dim", "Moderate", 4, "Narrow lanes near parking get crowded after 10 PM. Use main gate."),
            zone("Saket Metro Corridor", "New Delhi", "TRANSIT", 28.5208, 77.2015, 700, 74, "Good", "Moderate", 2, "Busy transit corridor with active CISF & women desk presence nearby."),
            zone("North Campus Ridge Road", "New Delhi", "CAMPUS", 28.6894, 77.2090, 900, 58, "Poor", "Low", 5, "Isolated forested stretch after dusk; avoid walking alone."),
            zone("Nehru Place Subway Exit", "New Delhi", "COMMERCIAL", 28.5494, 77.2519, 600, 66, "Dim", "Moderate", 3, "Use elevated crosswalk after 8 PM rather than the pedestrian subway."),
            zone("Bandra West Linking Road", "Mumbai", "MARKET", 19.0600, 72.8350, 800, 84, "Excellent", "High", 1, "High footfall until midnight with bright storefronts and patrolling."),
            zone("Colaba Causeway Promenade", "Mumbai", "COMMERCIAL", 18.9219, 72.8318, 750, 88, "Excellent", "High", 0, "Tourist zone with strong police visibility and 24x7 cabs."),
            zone("Kurla Station East Approach", "Mumbai", "TRANSIT", 19.0653, 72.8794, 800, 54, "Poor", "Moderate", 5, "Heavy congestion and dimly lit feeder lanes late at night."),
            zone("Indiranagar 100ft Road", "Bengaluru", "COMMERCIAL", 12.9719, 77.6412, 850, 83, "Good", "High", 1, "Active cafés, bright street lamps, and quick police response."),
            zone("Koramangala Sony Signal", "Bengaluru", "COMMERCIAL", 12.9365, 77.6285, 700, 75, "Good", "Moderate", 2, "Moderate crowd density; stay on main road after 11 PM."),
            zone("Silk Board Flyover Underpass", "Bengaluru", "HIGHWAY", 12.9177, 77.6238, 950, 49, "Poor", "Low", 6, "Sparse pedestrian presence and frequent poor lighting complaints."),
            zone("Banjara Hills Road 12", "Hyderabad", "RESIDENTIAL", 17.4126, 78.4347, 900, 89, "Excellent", "High", 0, "Safe residential enclave with active SHE Teams coverage."),
            zone("Secunderabad Station Gate 2", "Hyderabad", "TRANSIT", 17.4344, 78.5016, 750, 67, "Dim", "Moderate", 3, "Stay near main prepaid auto counter during late-night arrivals."),
            zone("Shivajinagar FC Road", "Pune", "CAMPUS", 18.5240, 73.8415, 750, 85, "Excellent", "High", 1, "Bright student area with reliable public transit and patrols."),
            zone("Sector 17 Plaza", "Chandigarh", "COMMERCIAL", 30.7415, 76.7825, 800, 92, "Excellent", "High", 0, "Very well lit, wide walkways, and fast 112 response times."),
            zone("MI Road Market Stretch", "Jaipur", "MARKET", 26.9154, 75.8065, 800, 79, "Good", "Moderate", 2, "Safe during evening market hours; fewer autos after 10:30 PM."),
            zone("Park Street Crossing", "Kolkata", "COMMERCIAL", 22.5515, 88.3531, 800, 84, "Excellent", "High", 1, "Well-patrolled central dining district with metro connectivity."),
            zone("T. Nagar Pondy Bazaar", "Chennai", "MARKET", 13.0418, 80.2341, 750, 86, "Excellent", "High", 1, "CCTV-monitored pedestrian plaza with women safety kiosks.")
        ));
    }

    private SafetyZone zone(String name, String city, String type, double lat, double lng,
                            int radius, int score, String lighting, String patrol, int reports, String notes) {
        SafetyZone z = new SafetyZone();
        z.setName(name);
        z.setCity(city);
        z.setAreaType(type);
        z.setCenterLat(lat);
        z.setCenterLng(lng);
        z.setRadiusMeters(radius);
        z.setSafetyScore(score);
        z.setLightingRating(lighting);
        z.setPatrolFrequency(patrol);
        z.setReportCount(reports);
        z.setNotes(notes);
        return z;
    }

    private void seedUsersAndPersonalData() {
        User ananya = new User();
        ananya.setFullName("Ananya Sharma");
        ananya.setEmail("ananya@raksha.app");
        ananya.setPhone("+91 98110 44512");
        ananya.setPasswordHash(passwordEncoder.encode("Raksha@123"));
        ananya.setRole("USER");
        ananya.setBloodGroup("O+");
        ananya.setAllergies("Penicillin");
        ananya.setMedicalNotes("Carries an asthma inhaler in handbag.");
        ananya.setHomeAddress("B-42, Safdarjung Enclave, New Delhi 110029");
        ananya.setCity("New Delhi");
        ananya.setEmergencyPin("4829");
        ananya.setLastLoginAt(LocalDateTime.now().minusHours(2));
        ananya = userRepo.save(ananya);

        User priya = new User();
        priya.setFullName("Priya Nair");
        priya.setEmail("priya@raksha.app");
        priya.setPhone("+91 98201 77890");
        priya.setPasswordHash(passwordEncoder.encode("Raksha@123"));
        priya.setRole("USER");
        priya.setBloodGroup("A+");
        priya.setHomeAddress("14 Pali Hill, Bandra West, Mumbai 400050");
        priya.setCity("Mumbai");
        priya.setEmergencyPin("9134");
        priya = userRepo.save(priya);

        String adminEmail = System.getenv("ADMIN_EMAIL");
        String adminPassword = System.getenv("ADMIN_PASSWORD");
        User admin = new User();
        admin.setFullName("Raksha Command Admin");
        admin.setEmail(adminEmail != null && !adminEmail.isBlank() ? adminEmail.trim().toLowerCase() : "admin@raksha.app");
        admin.setPhone("+91 11 4000 1122");
        admin.setPasswordHash(passwordEncoder.encode(adminPassword != null && !adminPassword.isBlank() ? adminPassword : "Admin@123"));
        admin.setRole("ADMIN");
        admin.setBloodGroup("B+");
        admin.setCity("New Delhi");
        admin.setHomeAddress("Raksha Operations Hub, Connaught Place, New Delhi");
        admin = userRepo.save(admin);

        // Emergency Contacts
        contactRepo.saveAll(List.of(
            contact(ananya, "Sunita Sharma", "Mother", "+919811044001", "sunita.sharma@example.com", 1, true),
            contact(ananya, "Rajesh Sharma", "Father", "+919811044002", "rajesh.sharma@example.com", 2, false),
            contact(ananya, "Kavya Verma", "Best Friend", "+919811044003", "kavya.v@example.com", 3, false),
            contact(ananya, "Vikram Mehta", "Flatmate", "+919811044004", "", 4, false),
            contact(priya, "Meera Nair", "Sister", "+919820177111", "meera.nair@example.com", 1, true),
            contact(priya, "Arjun Menon", "Partner", "+919820177112", "arjun.m@example.com", 2, false)
        ));

        // SOS Alerts History + Breadcrumbs
        SosAlert alert1 = sos(ananya, "RAK-2026-1001", "HIGH", "MANUAL_SOS", "RESOLVED",
                28.5535, 77.1942, "Hauz Khas Village, New Delhi", "Unfamiliar cab took wrong turn near Deer Park.", 68, 3, LocalDateTime.now().minusDays(5), "Reached hostel safely; police PCR arrived within 6 mins.");
        SosAlert alert2 = sos(ananya, "RAK-2026-1002", "FOLLOWING", "MISSED_CHECKIN", "RESOLVED",
                28.5245, 77.2066, "Saket Metro Gate 2, New Delhi", "Safe Walk check-in missed by 4 minutes.", 52, 3, LocalDateTime.now().minusDays(2), "Phone battery was on saver mode. Checked in safe.");
        SosAlert alert3 = sos(priya, "RAK-2026-1003", "CRITICAL", "MANUAL_SOS", "RESPONDING",
                19.0653, 72.8794, "Kurla Station East, Mumbai", "Requesting urgent escort near station east exit.", 41, 2, LocalDateTime.now().minusHours(6), null);
        SosAlert alert4 = sos(priya, "RAK-2026-1004", "MEDICAL", "SILENT", "RESOLVED",
                19.0510, 72.8286, "Bandra Reclamation, Mumbai", "Severe dizziness while commuting home.", 77, 2, LocalDateTime.now().minusDays(4), "Family picked up and visited Lilavati Emergency.");
        SosAlert alert5 = sos(ananya, "RAK-2026-1005", "HIGH", "MANUAL_SOS", "FALSE_ALARM",
                28.6315, 77.2167, "Connaught Place, New Delhi", "Accidental tap while testing Raksha SOS.", 91, 3, LocalDateTime.now().minusDays(1), "Marked as test drill.");
        sosRepo.saveAll(List.of(alert1, alert2, alert3, alert4, alert5));

        breadcrumbRepo.saveAll(List.of(
            crumb(ananya, alert1, 28.5494, 77.2001, 14.0, 28.5, "Trip Start", LocalDateTime.now().minusDays(5).minusMinutes(8)),
            crumb(ananya, alert1, 28.5512, 77.1973, 11.0, 22.0, "Midpoint", LocalDateTime.now().minusDays(5).minusMinutes(4)),
            crumb(ananya, alert1, 28.5535, 77.1942, 8.0, 4.0, "SOS Triggered", LocalDateTime.now().minusDays(5)),
            crumb(priya, alert3, 19.0620, 72.8760, 18.0, 5.2, "Walking", LocalDateTime.now().minusHours(6).minusMinutes(5)),
            crumb(priya, alert3, 19.0653, 72.8794, 10.0, 1.1, "SOS Triggered", LocalDateTime.now().minusHours(6))
        ));

        // Safe Walk Sessions
        safeWalkRepo.saveAll(List.of(
            walk(ananya, "Evening Metro Commute", "Connaught Place", "Safdarjung Enclave", 28.6315, 77.2167, 28.5670, 77.1980, 25, "CHECKED_IN", LocalDateTime.now().minusDays(3)),
            walk(ananya, "Library Return Walk", "IIT Gate", "SDA Market", 28.5450, 77.1926, 28.5480, 77.1995, 15, "CHECKED_IN", LocalDateTime.now().minusDays(1)),
            walk(ananya, "Dinner to Home Cab", "Saket Select Citywalk", "Safdarjung Enclave", 28.5285, 77.2190, 28.5670, 77.1980, 20, "OVERDUE_ALERTED", LocalDateTime.now().minusDays(2)),
            walk(priya, "Bandra Prom Walk", "Carter Road", "Pali Hill", 19.0625, 72.8220, 19.0598, 72.8266, 15, "CHECKED_IN", LocalDateTime.now().minusHours(12))
        ));

        // Community Safety Reports (16 diverse reports across India)
        reportRepo.saveAll(List.of(
            report(ananya, "Streetlights out near Ridge Road bend", "POOR_LIGHTING", "HIGH", "Five consecutive LED poles are off past 7 PM making the curve pitch dark.", "North Campus Ridge", "New Delhi", 28.6894, 77.2090, 24, true, "OPEN", 2),
            report(ananya, "Nehru Place pedestrian subway feels unsafe", "UNSAFE_TRANSIT", "HIGH", "Frequent loitering and flickering lights inside the underground crossing.", "Nehru Place", "New Delhi", 28.5494, 77.2519, 19, true, "OPEN", 3),
            report(ananya, "Well-lit 24x7 kiosk & PCR van at CP Block B", "SAFE_SPOT", "LOW", "Reliable police van parked near inner circle with bright visibility.", "Connaught Place", "New Delhi", 28.6328, 77.2197, 31, true, "RESOLVED", 1),
            report(ananya, "Pack of aggressive stray dogs behind park", "STRAY_HAZARD", "MEDIUM", "Late-evening walkers near Hauz Khas back lane should take the main road.", "Hauz Khas", "New Delhi", 28.5530, 77.1955, 11, false, "OPEN", 4),
            report(priya, "Dark feeder lane outside Kurla East exit", "POOR_LIGHTING", "CRITICAL", "Broken floodlight and no CCTV near auto stand after 9:30 PM.", "Kurla East", "Mumbai", 19.0653, 72.8794, 38, true, "OPEN", 1),
            report(priya, "Helpful women safety marshal near Dadar West", "SAFE_SPOT", "LOW", "Visible helpdesk officers assisting commuters during late rush hours.", "Dadar West", "Mumbai", 19.0268, 72.8397, 27, true, "RESOLVED", 5),
            report(priya, "Verbal harassment reported near bus stop", "HARASSMENT", "HIGH", "Group loitering near the unlit bus shelter at dusk. Informed local patrol.", "Andheri Link Road", "Mumbai", 19.1197, 72.8464, 15, true, "REVIEWED", 3),
            report(priya, "Phone snatching attempt on scooter", "THEFT", "HIGH", "Two riders approached pedestrians using phones along the empty lane.", "Bandra Reclamation", "Mumbai", 19.0510, 72.8286, 22, false, "OPEN", 2),
            report(admin, "Silk Board underpass lights non-functional", "POOR_LIGHTING", "CRITICAL", "Heavy traffic blind spot with unlit pedestrian path underneath the flyover.", "Silk Board", "Bengaluru", 12.9177, 77.6238, 42, true, "OPEN", 1),
            report(admin, "Indiranagar 100ft Rd safe late-night cabs", "SAFE_SPOT", "LOW", "Active street life, bright lighting, and steady police Hoysala patrol.", "Indiranagar", "Bengaluru", 12.9719, 77.6412, 29, true, "RESOLVED", 6),
            report(admin, "Suspicious unmarked van parked for hours", "SUSPICIOUS_ACTIVITY", "MEDIUM", "White van idling near empty hostel lane past 11 PM.", "Koramangala 4th Block", "Bengaluru", 12.9352, 77.6245, 9, false, "REVIEWED", 2),
            report(admin, "SHE Teams kiosk active at Banjara Hills", "SAFE_SPOT", "LOW", "Quick response desk and bright surroundings throughout the evening.", "Banjara Hills", "Hyderabad", 17.4126, 78.4347, 18, true, "RESOLVED", 4),
            report(admin, "Unlit stretch near Secunderabad Gate 2", "UNSAFE_TRANSIT", "MEDIUM", "Stick to the main prepaid auto booth during late-night train arrivals.", "Secunderabad", "Hyderabad", 17.4344, 78.5016, 14, false, "OPEN", 3),
            report(admin, "FC Road well-lit student corridor", "SAFE_SPOT", "LOW", "High visibility and regular patrolling near college gates.", "Shivajinagar", "Pune", 18.5240, 73.8415, 21, true, "RESOLVED", 5),
            report(admin, "Chain snatching alert near MI Road side lane", "THEFT", "HIGH", "Stay cautious in side alleys after shop closing hours.", "MI Road", "Jaipur", 26.9154, 75.8065, 13, true, "OPEN", 4),
            report(admin, "Sector 17 Plaza CCTV & emergency booth", "SAFE_SPOT", "LOW", "Emergency panic button pillar installed and clearly marked.", "Sector 17", "Chandigarh", 30.7415, 76.7825, 34, true, "RESOLVED", 2)
        ));

        // Activity Logs
        activityRepo.saveAll(List.of(
            log(admin, "ADMIN", "DATABASE_SEEDED", "Initialized Raksha database with 11 relational tables and nationwide directory.", "127.0.0.1", 6),
            log(ananya, "AUTH", "USER_LOGIN", "Logged in from mobile browser.", "103.21.58.12", 5),
            log(ananya, "CONTACT", "CONTACT_ADDED", "Added primary guardian Sunita Sharma (Mother).", "103.21.58.12", 4),
            log(ananya, "SOS", "ALERT_RESOLVED", "Resolved alert RAK-2026-1001 safely with PCR assistance.", "103.21.58.12", 3),
            log(priya, "SOS", "ALERT_TRIGGERED", "Triggered alert RAK-2026-1003 near Kurla Station East.", "49.36.112.44", 1),
            log(ananya, "REPORT", "REPORT_SUBMITTED", "Submitted poor lighting report at North Campus Ridge.", "103.21.58.12", 2)
        ));
    }

    private EmergencyContact contact(User user, String name, String rel, String phone, String email, int priority, boolean primary) {
        EmergencyContact c = new EmergencyContact();
        c.setUser(user);
        c.setName(name);
        c.setRelationship(rel);
        c.setPhone(phone);
        c.setEmail(email);
        c.setPriorityOrder(priority);
        c.setPrimary(primary);
        c.setNotifySms(true);
        c.setNotifyWhatsapp(true);
        c.setNotifyEmail(email != null && !email.isBlank());
        return c;
    }

    private SosAlert sos(User user, String code, String sev, String trigger, String status,
                         double lat, double lng, String addr, String msg, int battery, int notified,
                         LocalDateTime created, String note) {
        SosAlert a = new SosAlert();
        a.setUser(user);
        a.setAlertCode(code);
        a.setSeverity(sev);
        a.setTriggerType(trigger);
        a.setStatus(status);
        a.setLatitude(lat);
        a.setLongitude(lng);
        a.setAddressSnapshot(addr);
        a.setMessage(msg);
        a.setBatteryLevel(battery);
        a.setContactsNotified(notified);
        a.setCreatedAt(created);
        if (note != null) {
            a.setResolutionNote(note);
            a.setResolvedAt(created.plusMinutes(14));
        }
        return a;
    }

    private LocationBreadcrumb crumb(User u, SosAlert a, double lat, double lng, double acc, double spd, String label, LocalDateTime at) {
        LocationBreadcrumb b = new LocationBreadcrumb();
        b.setUser(u);
        b.setAlert(a);
        b.setLatitude(lat);
        b.setLongitude(lng);
        b.setAccuracyMeters(acc);
        b.setSpeedKmh(spd);
        b.setLabel(label);
        b.setRecordedAt(at);
        return b;
    }

    private SafeWalkSession walk(User u, String title, String from, String to,
                                 double slat, double slng, double dlat, double dlng,
                                 int mins, String status, LocalDateTime started) {
        SafeWalkSession s = new SafeWalkSession();
        s.setUser(u);
        s.setTitle(title);
        s.setStartLocation(from);
        s.setDestination(to);
        s.setStartLat(slat);
        s.setStartLng(slng);
        s.setDestLat(dlat);
        s.setDestLng(dlng);
        s.setExpectedMinutes(mins);
        s.setStartedAt(started);
        s.setCheckInDeadline(started.plusMinutes(mins));
        s.setCompletedAt(started.plusMinutes(mins - 2));
        s.setStatus(status);
        s.setGuardianNotified("OVERDUE_ALERTED".equals(status));
        return s;
    }

    private SafetyReport report(User u, String title, String cat, String sev, String desc,
                                String area, String city, double lat, double lng,
                                int votes, boolean verified, String status, int daysAgo) {
        SafetyReport r = new SafetyReport();
        r.setUser(u);
        r.setTitle(title);
        r.setCategory(cat);
        r.setSeverity(sev);
        r.setDescription(desc);
        r.setAreaName(area);
        r.setCity(city);
        r.setLatitude(lat);
        r.setLongitude(lng);
        r.setUpvotes(votes);
        r.setVerified(verified);
        r.setStatus(status);
        r.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        return r;
    }

    private ActivityLog log(User u, String cat, String action, String details, String ip, int hoursAgo) {
        ActivityLog a = new ActivityLog();
        a.setUser(u);
        a.setCategory(cat);
        a.setAction(action);
        a.setDetails(details);
        a.setIpAddress(ip);
        a.setCreatedAt(LocalDateTime.now().minusHours(hoursAgo));
        return a;
    }
}
