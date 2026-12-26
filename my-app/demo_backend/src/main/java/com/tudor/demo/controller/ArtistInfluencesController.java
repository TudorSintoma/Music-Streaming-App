package com.tudor.demo.controller;

import com.tudor.demo.dto.ArtistInfluencesDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.Artist;
import com.tudor.demo.model.ArtistInfluence;
import com.tudor.demo.repository.ArtistInfluencesRepository;
import com.tudor.demo.service.ArtistInfluencesService;
import com.tudor.demo.service.ArtistService;
import com.tudor.demo.utils.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/artist-influences")
public class ArtistInfluencesController {

    private final ArtistInfluencesService artistInfluencesService;
    private final ArtistInfluencesRepository artistInfluencesRepository;
    private final ArtistService artistService;
    private final CurrentUser currentUser;

    @GetMapping
    public List<ArtistInfluence> getAllArtistInfluences() {
        return artistInfluencesService.getAllInfluences();
    }

    @GetMapping("/artist/{artistId}")
    public List<ArtistInfluence> getInfluencesByArtist(@PathVariable Integer artistId) {
        Artist artist = artistService.getArtistById(artistId);
        return artistInfluencesService.getInfluencesByArtist(artist);
    }

    @GetMapping("/influenced-by/{influencedById}")
    public List<ArtistInfluence> getInfluencesByInfluencedBy(@PathVariable Integer influencedById) {
        Artist influencedBy = artistService.getArtistById(influencedById);
        return artistInfluencesService.getInfluencesByInfluencedBy(influencedBy);
    }

    @PostMapping
    public ArtistInfluence createArtistInfluence(@Valid @RequestBody ArtistInfluencesDTO dto) {
        requireOwnArtist(dto.getArtistId());
        return artistInfluencesService.addInfluence(dto);
    }

    @PutMapping("/{id}")
    public ArtistInfluence updateArtistInfluence(@PathVariable Integer id, @Valid @RequestBody ArtistInfluencesDTO dto) {
        requireOwnInfluence(id);
        requireOwnArtist(dto.getArtistId());
        return artistInfluencesService.updateInfluence(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteArtistInfluence(@PathVariable Integer id) {
        requireOwnInfluence(id);
        artistInfluencesService.deleteInfluence(id);
        return ResponseEntity.noContent().build();
    }

    private void requireOwnArtist(Integer artistId) {
        currentUser.requireSelf(artistService.getArtistById(artistId).getUser());
    }

    private void requireOwnInfluence(Integer id) {
        ArtistInfluence influence = artistInfluencesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Influence with ID " + id + " not found"));
        currentUser.requireSelf(influence.getArtist().getUser());
    }
}
