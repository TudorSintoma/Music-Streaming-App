package com.tudor.demo.controller;

import com.tudor.demo.utils.CurrentUser;
import com.tudor.demo.model.Genre;
import com.tudor.demo.dto.UserDisplayDTO;
import com.tudor.demo.model.Artist;
import com.tudor.demo.dto.ArtistDTO;
import com.tudor.demo.model.User;
import com.tudor.demo.service.ArtistService;
import com.tudor.demo.service.UserService;
import io.micrometer.common.KeyValues;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@AllArgsConstructor
public class ArtistController {
    private final ArtistService artistService;
    private final UserService userService;
    private final CurrentUser currentUser;

    @GetMapping("/artists")
    public List<Artist> getAllArtists() {
        return artistService.getArtists();
    }

    @GetMapping("/artists/{id}")
    public ResponseEntity<Artist> getArtistById(@PathVariable Integer id) {
        Artist artist = artistService.getArtistById(id);
        return ResponseEntity.ok(artist);
    }

    @GetMapping("/artists/user/{userId}")
    public ResponseEntity<Artist> getArtistByUser(@PathVariable Integer userId) {
        User user = userService.getUserById(userId);
        Artist artist = artistService.getArtistByUser(user);
        return ResponseEntity.ok(artist);
    }

    @GetMapping("/artists/genre/{genreId}")
    public ResponseEntity<List<UserDisplayDTO>> getArtistsByGenre(@PathVariable Integer genreId) {
        List<ArtistDTO> artists = artistService.getArtistsByGenre(genreId);

        List<Integer> userIds = artists.stream()
                .map(ArtistDTO::getUser)
                .filter(Objects::nonNull)
                .map(User::getUserId)
                .collect(Collectors.toList());

        List<UserDisplayDTO> userSummaries = userService.getUserSummariesByIds(userIds);

        userSummaries.forEach(userDisplayDTO -> {
            User user = userService.getUserById(userDisplayDTO.getUserId());
            if (user != null && user.getImagePath() != null) {
                String encodedImagePath = URLEncoder.encode(user.getImagePath(), StandardCharsets.UTF_8);
                userDisplayDTO.setImagePath(encodedImagePath);
            }
        });

        return ResponseEntity.ok(userSummaries);
    }


    @PostMapping("/update-genre")
    public ResponseEntity<String> updateGenre(@RequestBody Map<String, Integer> body) {
        Integer genreId = body.get("genreId");
        if (genreId == null || Genre.fromId(genreId) == null) {
            throw new IllegalArgumentException("Unknown genre");
        }
        return ResponseEntity.ok(artistService.updateGenre(currentUser.get().getEmail(), genreId));
    }
}
