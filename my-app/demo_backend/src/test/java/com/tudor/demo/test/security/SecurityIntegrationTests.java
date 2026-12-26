package com.tudor.demo.test.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tudor.demo.repository.UserRepository;
import com.tudor.demo.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs attacks against the whole application, including the real security filter chain. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTests {

    private static final String PASSWORD = "secret1!";

    @TempDir
    static Path uploadDir;

    @DynamicPropertySource
    static void uploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.upload-dir", () -> uploadDir.resolve("album").toString());
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private UserRepository userRepository;
    @MockitoBean
    private EmailService emailService;

    private record Account(int userId, String email, String token) {
    }

    // --- helpers

    private ResultActions send(MockHttpServletRequestBuilder request, Object body, String token) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body));
        }
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(request);
    }

    private JsonNode json(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private Account signUp() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        JsonNode body = json(send(post("/create-account"),
                Map.of("fullName", "User " + email, "email", email, "password", PASSWORD), null)
                .andExpect(status().isCreated()));
        return new Account(body.get("userId").asInt(), email, body.get("token").asText());
    }

    private Account signUpAs(String type) throws Exception {
        Account account = signUp();
        JsonNode body = json(send(post("/add-account-type"), Map.of("accountType", type), account.token())
                .andExpect(status().isOk()));
        return new Account(account.userId(), account.email(), body.get("token").asText());
    }

    private int createPlaylist(Account owner) throws Exception {
        return json(send(post("/playlists"), Map.of("name", "Mine"), owner.token())
                .andExpect(status().isOk())).get("id").asInt();
    }

    private int createAlbum(Account artist) throws Exception {
        return json(send(post("/albums"), Map.of("name", "Album", "releaseYear", 2020), artist.token())
                .andExpect(status().isOk())).get("id").asInt();
    }

    private int createSong(Account artist) throws Exception {
        return json(send(post("/songs"), Map.of("name", "Song", "albumId", createAlbum(artist)), artist.token())
                .andExpect(status().isOk())).get("id").asInt();
    }

    // --- anonymous access

    @Test
    void anonymousUsersCannotReadOrChangeAccounts() throws Exception {
        Account victim = signUp();
        send(get("/users"), null, null).andExpect(status().isUnauthorized());
        send(get("/users/" + victim.userId()), null, null).andExpect(status().isUnauthorized());
        send(put("/users/" + victim.userId()), Map.of("fullName", "Hacked"), null).andExpect(status().isUnauthorized());
        send(delete("/users/" + victim.userId()), null, null).andExpect(status().isUnauthorized());
        assertTrue(userRepository.existsById(victim.userId()));
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        send(get("/users"), null, "not.a.token").andExpect(status().isUnauthorized());
    }

    @Test
    void genresStayPublic() throws Exception {
        send(get("/genres"), null, null).andExpect(status().isOk());
        send(get("/genres/names"), null, null).andExpect(status().isOk());
    }

    // --- accounts

    @Test
    void responsesNeverContainPasswordHashesOrOtherPeoplesEmails() throws Exception {
        Account victim = signUpAs("Artist");
        Account caller = signUpAs("Listener");
        createAlbum(victim);
        for (String path : new String[]{"/users", "/users/" + victim.userId(), "/artists", "/albums"}) {
            send(get(path), null, caller.token())
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("$2a$"))))
                    .andExpect(content().string(not(containsString("\"password\""))))
                    .andExpect(content().string(not(containsString("\"email\""))));
        }
    }

    @Test
    void loginReturnsOwnDetailsWithoutPasswordAndRejectsWrongPassword() throws Exception {
        Account account = signUpAs("Listener");
        send(post("/login"), Map.of("email", account.email(), "password", PASSWORD), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(account.email()))
                .andExpect(jsonPath("$.role").value("listener"))
                .andExpect(jsonPath("$.password").doesNotExist());
        send(post("/login"), Map.of("email", account.email(), "password", "wrong1!"), null)
                .andExpect(status().isUnauthorized());
        send(post("/token"), Map.of("email", account.email(), "password", "wrong1!"), null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordsAreStoredHashed() throws Exception {
        Account account = signUp();
        String stored = userRepository.findById(account.userId()).orElseThrow().getPassword();
        assertTrue(stored.startsWith("$2"));
    }

    @Test
    void weakPasswordsAndDuplicateEmailsAreRejected() throws Exception {
        Account account = signUp();
        send(post("/create-account"), Map.of("fullName", "Weak", "email", "weak@example.com", "password", "abc"), null)
                .andExpect(status().isBadRequest());
        send(post("/create-account"), Map.of("fullName", "Copy", "email", account.email(), "password", PASSWORD), null)
                .andExpect(status().isConflict());
    }

    @Test
    void accountTypeCannotBeClaimedWithSomeoneElsesEmail() throws Exception {
        Account victim = signUp();
        Account attacker = signUp();
        Map<String, String> body = Map.of("email", victim.email(), "accountType", "Listener");

        send(post("/add-account-type"), body, null).andExpect(status().isUnauthorized());
        send(post("/add-account-type"), body, attacker.token()).andExpect(status().isOk());

        assertNull(userRepository.findById(victim.userId()).orElseThrow().getRole());
        assertEquals("listener", userRepository.findById(attacker.userId()).orElseThrow().getRole());
    }

    @Test
    void accountTypeCannotBeChangedLater() throws Exception {
        Account listener = signUpAs("Listener");
        send(post("/add-account-type"), Map.of("accountType", "Artist"), listener.token())
                .andExpect(status().isBadRequest());
    }

    @Test
    void usersCanOnlyEditThemselves() throws Exception {
        Account victim = signUp();
        Account attacker = signUp();
        send(put("/users/" + victim.userId()), Map.of("fullName", "Hacked"), attacker.token()).andExpect(status().isForbidden());
        send(delete("/users/" + victim.userId()), null, attacker.token()).andExpect(status().isForbidden());

        // Extra fields such as a new role or password are ignored
        send(put("/users/" + attacker.userId()),
                Map.of("fullName", "New Name", "role", "artist", "password", "plain"), attacker.token())
                .andExpect(status().isOk());
        var saved = userRepository.findById(attacker.userId()).orElseThrow();
        assertEquals("New Name", saved.getFullName());
        assertNull(saved.getRole());
        assertTrue(saved.getPassword().startsWith("$2"));
    }

    // --- password reset

    @Test
    void passwordResetSendsTokenByEmailOnly() throws Exception {
        Account account = signUp();
        String known = send(post("/api/password-reset/request"), Map.of("email", account.email()), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String unknown = send(post("/api/password-reset/request"), Map.of("email", "nobody@example.com"), null)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(known, unknown);
        verify(emailService, never()).sendPasswordResetEmail(eq("nobody@example.com"), any());

        // A second request must work too, and replaces the first link
        send(post("/api/password-reset/request"), Map.of("email", account.email()), null).andExpect(status().isOk());
        ArgumentCaptor<String> links = ArgumentCaptor.forClass(String.class);
        verify(emailService, org.mockito.Mockito.times(2)).sendPasswordResetEmail(eq(account.email()), links.capture());
        String oldToken = links.getAllValues().get(0).split("token=")[1];
        String newToken = links.getAllValues().get(1).split("token=")[1];

        String confirm = "/api/password-reset/confirm";
        send(post(confirm), Map.of("token", oldToken, "newPassword", "changed1!"), null).andExpect(status().isBadRequest());
        send(post(confirm), Map.of("token", newToken, "newPassword", "weak"), null).andExpect(status().isBadRequest());
        send(post(confirm), Map.of("token", newToken, "newPassword", "changed1!"), null).andExpect(status().isOk());
        send(post(confirm), Map.of("token", newToken, "newPassword", "changed2!"), null).andExpect(status().isBadRequest());
        send(post("/login"), Map.of("email", account.email(), "password", "changed1!"), null).andExpect(status().isOk());
        send(post("/login"), Map.of("email", account.email(), "password", PASSWORD), null).andExpect(status().isUnauthorized());
    }

    // --- listeners

    @Test
    void playlistsArePrivateToTheirOwner() throws Exception {
        Account owner = signUpAs("Listener");
        Account attacker = signUpAs("Listener");
        int song = createSong(signUpAs("Artist"));
        int playlist = createPlaylist(owner);
        Map<String, Integer> entry = Map.of("playlistId", playlist, "songId", song);

        send(post("/playlist-songs"), entry, owner.token()).andExpect(status().isOk());
        send(get("/playlist-songs/playlist/" + playlist), null, owner.token())
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].songId").value(song));

        send(get("/playlists/" + playlist), null, attacker.token()).andExpect(status().isForbidden());
        send(get("/playlists/user/" + owner.userId()), null, attacker.token()).andExpect(status().isForbidden());
        send(put("/playlists/" + playlist), Map.of("name", "Hacked"), attacker.token()).andExpect(status().isForbidden());
        send(delete("/playlists/" + playlist), null, attacker.token()).andExpect(status().isForbidden());
        send(post("/playlist-songs"), entry, attacker.token()).andExpect(status().isForbidden());
        send(get("/playlist-songs/playlist/" + playlist), null, attacker.token()).andExpect(status().isForbidden());
        // Songs must not reveal whose playlists they are in
        send(get("/songs/" + song), null, attacker.token())
                .andExpect(status().isOk()).andExpect(jsonPath("$.playlistSongs").doesNotExist());
    }

    @Test
    void userIdInTheBodyIsIgnored() throws Exception {
        Account victim = signUpAs("Listener");
        Account attacker = signUpAs("Listener");
        int song = createSong(signUpAs("Artist"));

        send(post("/likes"), Map.of("userId", victim.userId(), "songId", song), attacker.token())
                .andExpect(status().isOk()).andExpect(content().string("1"));
        send(post("/playlists"), Map.of("userId", victim.userId(), "name", "Planted"), attacker.token()).andExpect(status().isOk());

        send(get("/likes/user/" + victim.userId()), null, victim.token()).andExpect(jsonPath("$.length()").value(0));
        send(get("/likes/user/" + attacker.userId()), null, attacker.token()).andExpect(jsonPath("$[0].songId").value(song));
        send(get("/likes/user/" + victim.userId()), null, attacker.token()).andExpect(status().isForbidden());
        send(get("/playlists/user/" + victim.userId()), null, victim.token()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void followsOnlyWorkForOwnListenerProfile() throws Exception {
        Account victim = signUpAs("Listener");
        Account attacker = signUpAs("Listener");
        Account artist = signUpAs("Artist");
        int listenerId = json(send(get("/listeners/user/" + victim.userId()), null, victim.token())).get("listenerId").asInt();
        int artistId = json(send(get("/artists/user/" + artist.userId()), null, victim.token())).get("artistId").asInt();
        Map<String, Integer> follow = Map.of("listenerId", listenerId, "artistId", artistId);

        send(post("/follows"), follow, attacker.token()).andExpect(status().isForbidden());
        send(post("/follows"), follow, victim.token()).andExpect(status().isOk());
        send(get("/follows/check?listenerId=" + listenerId + "&artistId=" + artistId), null, victim.token())
                .andExpect(jsonPath("$.isFollowing").value(true));
        send(get("/follows/listener/" + listenerId), null, attacker.token()).andExpect(status().isForbidden());
        send(delete("/follows"), follow, attacker.token()).andExpect(status().isForbidden());
        send(delete("/follows"), follow, victim.token()).andExpect(status().isNoContent());
    }

    // --- artists

    @Test
    void onlyTheOwningArtistCanChangeAlbumsAndSongs() throws Exception {
        Account owner = signUpAs("Artist");
        Account otherArtist = signUpAs("Artist");
        Account listener = signUpAs("Listener");
        int album = createAlbum(owner);
        int song = createSong(owner);

        for (Account attacker : new Account[]{otherArtist, listener}) {
            send(put("/albums/" + album), Map.of("name", "Hacked"), attacker.token()).andExpect(status().isForbidden());
            send(delete("/albums/" + album), null, attacker.token()).andExpect(status().isForbidden());
            send(post("/songs"), Map.of("name", "Hacked", "albumId", album), attacker.token()).andExpect(status().isForbidden());
            send(delete("/songs/" + song), null, attacker.token()).andExpect(status().isForbidden());
        }
        send(put("/songs/" + song), Map.of("name", "Renamed", "albumId", album, "likes", 9999), owner.token())
                .andExpect(status().isOk()).andExpect(jsonPath("$.likes").value(0));
    }

    @Test
    void artistsCanOnlySetTheirOwnGenreAndInfluences() throws Exception {
        Account artist = signUpAs("Artist");
        Account other = signUpAs("Artist");
        int artistId = json(send(get("/artists/user/" + artist.userId()), null, artist.token())).get("artistId").asInt();
        int otherId = json(send(get("/artists/user/" + other.userId()), null, artist.token())).get("artistId").asInt();

        send(post("/update-genre"), Map.of("genreId", 3), null).andExpect(status().isUnauthorized());
        send(post("/update-genre"), Map.of("genreId", 3), artist.token()).andExpect(status().isOk());
        send(get("/artists/" + artistId), null, artist.token()).andExpect(jsonPath("$.genre").value("JAZZ"));

        send(post("/artist-influences"), Map.of("artistId", otherId, "influencedById", artistId), artist.token())
                .andExpect(status().isForbidden());
        send(post("/artist-influences"), Map.of("artistId", artistId, "influencedById", otherId), artist.token())
                .andExpect(status().isOk());
    }

    // --- uploads

    @Test
    void uploadsCannotEscapeTheUploadFolderOrContainNonImages() throws Exception {
        Account artist = signUpAs("Artist");
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", png);

        mockMvc.perform(multipart("/albums/upload-cover")
                        .file(new MockMultipartFile("file", "../../evil.jsp", "image/png", png.toByteArray()))
                        .header("Authorization", "Bearer " + artist.token()))
                .andExpect(status().isOk())
                .andExpect(content().string(matchesPattern("/images/album/cover-[0-9a-f-]{36}\\.png")));
        assertFalse(Files.exists(uploadDir.resolve("evil.jsp")));

        mockMvc.perform(multipart("/albums/upload-cover")
                        .file(new MockMultipartFile("file", "cover.png", "image/png", "<script>".getBytes()))
                        .header("Authorization", "Bearer " + artist.token()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/albums/upload")
                        .file(new MockMultipartFile("image", "cover.png", "image/png", png.toByteArray()))
                        .param("name", "Uploaded").param("releaseYear", "2024").param("songs", "[{\"name\":\"One\"}]")
                        .header("Authorization", "Bearer " + artist.token()))
                .andExpect(status().isOk());
        send(get("/albums/user/" + artist.userId()), null, artist.token())
                .andExpect(jsonPath("$[0].name").value("Uploaded"))
                .andExpect(jsonPath("$[0].songs[0].name").value("One"));
    }
}
