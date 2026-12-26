package com.tudor.demo.controller;

import com.tudor.demo.dto.PlaylistDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.Playlist;
import com.tudor.demo.service.PlaylistService;
import com.tudor.demo.utils.CurrentUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/playlists")
public class PlaylistController {

    private final PlaylistService playlistService;
    private final CurrentUser currentUser;

    @GetMapping("/{id}")
    public Playlist getById(@PathVariable Integer id) {
        return requireOwn(id);
    }

    @GetMapping("/user/{userId}")
    public List<Playlist> getPlaylistsByUserId(@PathVariable int userId) {
        currentUser.requireSelf(userId);
        return playlistService.getPlaylistsByUserId(userId);
    }

    @PostMapping
    public Playlist create(@RequestBody PlaylistDTO dto) {
        dto.setUserId(currentUser.get().getUserId());
        return playlistService.createPlaylist(dto);
    }

    @PutMapping("/{id}")
    public Playlist update(@PathVariable Integer id, @RequestBody PlaylistDTO dto) {
        dto.setUserId(requireOwn(id).getUser().getUserId());
        return playlistService.updatePlaylist(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        requireOwn(id);
        playlistService.deletePlaylist(id);
        return ResponseEntity.noContent().build();
    }

    private Playlist requireOwn(Integer id) {
        Playlist playlist = playlistService.getPlaylistById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist with id " + id + " not found"));
        currentUser.requireSelf(playlist.getUser());
        return playlist;
    }
}
