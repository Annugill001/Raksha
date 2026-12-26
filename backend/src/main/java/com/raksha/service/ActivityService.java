package com.raksha.service;

import com.raksha.entity.ActivityLog;
import com.raksha.entity.User;
import com.raksha.repository.ActivityLogRepository;
import com.raksha.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ActivityService {

    private final ActivityLogRepository logRepository;
    private final UserRepository userRepository;

    public ActivityService(ActivityLogRepository logRepository, UserRepository userRepository) {
        this.logRepository = logRepository;
        this.userRepository = userRepository;
    }

    public void log(User user, String category, String action, String details, String ip) {
        ActivityLog entry = new ActivityLog();
        entry.setUser(user);
        entry.setCategory(category);
        entry.setAction(action);
        entry.setDetails(details != null && details.length() > 395 ? details.substring(0, 395) : details);
        entry.setIpAddress(ip);
        logRepository.save(entry);
    }

    public Optional<User> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(auth.getName());
    }

    public User requireCurrentUser() {
        return getCurrentUser().orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
    }
}
