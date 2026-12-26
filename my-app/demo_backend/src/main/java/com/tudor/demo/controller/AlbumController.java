package com.tudor.demo.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tudor.demo.dto.AlbumDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.Album;
import com.tudor.demo.model.Song;
import com.tudor.demo.repository.AlbumRepository;
import com.tudor.demo.repository.SongRepository;
import com.tudor.demo.service.AlbumService;
import com.tudor.demo.service.ImageStorageService;
import com.tudor.demo.utils.CurrentUser;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/albums")
public class AlbumController {

    private final AlbumService albumService;
    private final SongRepository songRepository;
    private final AlbumRepository albumRepository;
    private final ImageStorageService imageStorage;
    private final ObjectMapper objectMapper;
    private final CurrentUser currentUser;

    @GetMapping
    public List<Album> getAll() {
        return albumService.getAllAlbums();
    }

    @GetMapping("/{id}")
    public Album getById(@PathVariable Integer id) {
        return find(id);
    }

    @GetMapping("/user/{userId}")
    public List<Album> getAlbumsByUserId(@PathVariable int userId) {
        return albumService.getAlbumsByUserId(userId);
    }

    @PostMapping
    public Album create(@RequestBody AlbumDTO dto) {
        dto.setUserId(currentUser.get().getUserId());
        return albumService.createAlbum(dto);
    }

    @PutMapping("/{id}")
    public Album update(@PathVariable Integer id, @RequestBody AlbumDTO dto) {
        dto.setUserId(requireOwn(id).getUser().getUserId());
        return albumService.updateAlbum(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        requireOwn(id);
        albumService.deleteAlbum(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String uploadAlbum(
            @RequestParam("name") String name,
            @RequestParam("releaseYear") Integer releaseYear,
            @RequestParam("image") MultipartFile image,
            @RequestParam("songs") String songsJson
    ) throws IOException {
        List<Map<String, String>> songs = parseSongs(songsJson);

        Album album = new Album();
        album.setName(name);
        album.setUser(currentUser.get());
        album.setReleaseYear(releaseYear);
        album.setImagePath(imageStorage.saveAlbumCover(image));
        Album savedAlbum = albumRepository.save(album);

        for (Map<String, String> songData : songs) {
            Song song = new Song();
            song.setName(songData.get("name"));
            song.setAlbum(savedAlbum);
            song.setLikes(0);
            songRepository.save(song);
        }
        return "Album and songs uploaded successfully";
    }

    @PostMapping("/upload-cover")
    public String uploadCover(@RequestParam("file") MultipartFile file) throws IOException {
        return imageStorage.saveAlbumCover(file);
    }

    private List<Map<String, String>> parseSongs(String songsJson) {
        try {
            return objectMapper.readValue(songsJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid song list");
        }
    }

    private Album find(Integer id) {
        return albumService.getAlbumById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Album with id " + id + " not found"));
    }

    private Album requireOwn(Integer id) {
        Album album = find(id);
        currentUser.requireSelf(album.getUser());
        return album;
    }
}
