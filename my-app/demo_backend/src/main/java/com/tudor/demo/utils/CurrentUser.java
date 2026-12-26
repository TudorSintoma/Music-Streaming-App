package com.tudor.demo.utils;

import com.tudor.demo.model.User;
import com.tudor.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Identifies the caller from the verified JWT, never from ids or emails sent by the client. */
@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;

    public User get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new AccessDeniedException("Not signed in");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Unknown account"));
    }

    public void requireSelf(User owner) {
        requireSelf(owner == null ? null : owner.getUserId());
    }

    public void requireSelf(Integer userId) {
        if (!get().getUserId().equals(userId)) {
            throw new AccessDeniedException("Resource belongs to another user");
        }
    }
}
