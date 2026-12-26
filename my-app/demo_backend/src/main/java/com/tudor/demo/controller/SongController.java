package com.tudor.demo.controller;

import com.tudor.demo.dto.SongDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.Album;
import com.tudor.demo.model.Song;
import com.tudor.demo.service.AlbumService;
import com.tudor.demo.service.SongService;
import com.tudor.demo.utils.CurrentUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/songs")
public class SongController {

    private final SongService songService;
    private final AlbumService albumService;
    private final CurrentUser currentUser;

    @GetMapping
    public List<Song> getAll() {
        return songService.getAllSongs();
    }

    @GetMapping("/{id}")
    public Song getById(@PathVariable Integer id) {
        return find(id);
    }

    @GetMapping("/album/{albumId}")
    public List<Song> getSongsByAlbumId(@PathVariable int albumId) {
        return songService.getSongsByAlbumId(albumId);
    }

    @PostMapping
    public Song create(@RequestBody SongDTO dto) {
        requireOwnAlbum(dto.getAlbumId());
        dto.setLikes(0);
        return songService.createSong(dto);
    }

    @PutMapping("/{id}")
    public Song update(@PathVariable Integer id, @RequestBody SongDTO dto) {
        Song song = requireOwn(id);
        requireOwnAlbum(dto.getAlbumId());
        dto.setLikes(song.getLikes()); // only changes through /likes
        return songService.updateSong(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        requireOwn(id);
        songService.deleteSong(id);
        return ResponseEntity.noContent().build();
    }

    private Song find(Integer id) {
        return songService.getSongById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Song with id " + id + " not found"));
    }

    private Song requireOwn(Integer id) {
        Song song = find(id);
        currentUser.requireSelf(song.getAlbum() == null ? null : song.getAlbum().getUser());
        return song;
    }

    private void requireOwnAlbum(Integer albumId) {
        if (albumId == null) {
            throw new IllegalArgumentException("Album ID is required");
        }
        Album album = albumService.getAlbumById(albumId)
                .orElseThrow(() -> new ResourceNotFoundException("Album with id " + albumId + " not found"));
        currentUser.requireSelf(album.getUser());
    }
}
