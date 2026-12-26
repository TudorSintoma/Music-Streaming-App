package com.tudor.demo.controller;

import com.tudor.demo.dto.FollowDTO;
import com.tudor.demo.model.Follow;
import com.tudor.demo.model.Listener;
import com.tudor.demo.repository.FollowRepository;
import com.tudor.demo.service.FollowService;
import com.tudor.demo.service.ListenerService;
import com.tudor.demo.utils.CurrentUser;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/follows")
public class FollowController {

    private final FollowService followService;
    private final FollowRepository followRepository;
    private final ListenerService listenerService;
    private final CurrentUser currentUser;

    @GetMapping("/listener/{listenerId}")
    public List<Follow> getFollowsByListenerId(@PathVariable Integer listenerId) {
        requireOwnListener(listenerId);
        return followRepository.findByListenerListenerId(listenerId);
    }

    @GetMapping("/check")
    public Map<String, Boolean> checkIfFollowing(@RequestParam int listenerId, @RequestParam int artistId) {
        requireOwnListener(listenerId);
        return Map.of("isFollowing", followService.isFollowing(listenerId, artistId));
    }

    @PostMapping
    public Follow create(@RequestBody FollowDTO dto) {
        requireOwnListener(dto.getListenerId());
        return followService.createFollow(dto);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@RequestBody FollowDTO dto) {
        requireOwnListener(dto.getListenerId());
        followService.deleteFollow(dto);
        return ResponseEntity.noContent().build();
    }

    private void requireOwnListener(Integer listenerId) {
        Listener own = listenerService.getListenerByUser(currentUser.get());
        if (!own.getListenerId().equals(listenerId)) {
            throw new AccessDeniedException("Listener profile belongs to another user");
        }
    }
}
