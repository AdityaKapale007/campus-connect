package com.campusconnect.service;

import com.campusconnect.entity.Notification;
import com.campusconnect.entity.User;
import com.campusconnect.entity.enums.Enums.NotificationType;
import com.campusconnect.repository.NotificationRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public void notifyUser(User user, String title, String message, NotificationType type, String linkSection) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message.length() > 490 ? message.substring(0, 490) : message);
        n.setType(type);
        n.setLinkSection(linkSection);
        notificationRepository.save(n);
    }

    public void notifyUserId(Long userId, String title, String message, NotificationType type, String linkSection) {
        userRepository.findById(userId).ifPresent(u -> notifyUser(u, title, message, type, linkSection));
    }

    public void notifyAllActive(String title, String message, NotificationType type, String linkSection) {
        userRepository.findAll().stream()
                .filter(User::isActive)
                .forEach(u -> notifyUser(u, title, message, type, linkSection));
    }
}
