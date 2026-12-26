package com.tudor.demo.controller;

import com.tudor.demo.dto.PlaylistSongDTO;
import com.tudor.demo.dto.PlaylistSongResponseDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.Album;
import com.tudor.demo.model.Playlist;
import com.tudor.demo.model.PlaylistSong;
import com.tudor.demo.model.Song;
import com.tudor.demo.repository.PlaylistSongRepository;
import com.tudor.demo.service.PlaylistService;
import com.tudor.demo.service.PlaylistSongService;
import com.tudor.demo.utils.CurrentUser;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/playlist-songs")
public class PlaylistSongController {

    private final PlaylistSongService playlistSongService;
    private final PlaylistSongRepository playlistSongRepository;
    private final PlaylistService playlistService;
    private final CurrentUser currentUser;

    @GetMapping("/playlist/{playlistId}")
    public List<PlaylistSongResponseDTO> getSongsByPlaylist(@PathVariable Integer playlistId) {
        requireOwnPlaylist(playlistId);
        return playlistSongRepository.findByPlaylistId(playlistId).stream()
                .map(PlaylistSong::getSong)
                .filter(Objects::nonNull)
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    public PlaylistSong create(@RequestBody PlaylistSongDTO dto) {
        requireOwnPlaylist(dto.getPlaylistId());
        return playlistSongService.createPlaylistSong(dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        PlaylistSong entry = playlistSongRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist entry with id " + id + " not found"));
        currentUser.requireSelf(entry.getPlaylist().getUser());
        playlistSongService.deletePlaylistSong(id);
        return ResponseEntity.noContent().build();
    }

    private void requireOwnPlaylist(Integer playlistId) {
        Playlist playlist = playlistService.getPlaylistById(playlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist with id " + playlistId + " not found"));
        currentUser.requireSelf(playlist.getUser());
    }

    private PlaylistSongResponseDTO toResponse(Song song) {
        Album album = song.getAlbum(); // might be null
        return new PlaylistSongResponseDTO(
                song.getId(),
                song.getName(),
                album != null ? album.getId() : null,
                album != null ? album.getName() : null,
                album != null ? album.getImagePath() : null
        );
    }
}
