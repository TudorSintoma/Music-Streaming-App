package com.tudor.demo.controller;

import com.tudor.demo.dto.LikeDTO;
import com.tudor.demo.model.Like;
import com.tudor.demo.repository.SongRepository;
import com.tudor.demo.service.LikeService;
import com.tudor.demo.utils.CurrentUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/likes")
public class LikeController {

    private final LikeService likeService;
    private final SongRepository songRepository;
    private final CurrentUser currentUser;

    @GetMapping("/user/{userId}")
    public List<Like> getLikesByUser(@PathVariable int userId) {
        currentUser.requireSelf(userId);
        return likeService.getLikesByUserId(userId);
    }

    /** Likes or unlikes as the signed-in user and returns the new like count. */
    @PostMapping
    public Integer toggleLike(@RequestBody LikeDTO likeDTO) {
        likeService.toggleLike(currentUser.get().getUserId(), likeDTO.getSongId());
        return songRepository.findById(likeDTO.getSongId()).orElseThrow().getLikes();
    }
}
