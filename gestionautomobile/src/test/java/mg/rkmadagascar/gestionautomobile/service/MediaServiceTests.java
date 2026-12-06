package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import mg.rkmadagascar.gestionautomobile.dto.VideoMediaRequest;
import mg.rkmadagascar.gestionautomobile.entity.Media;
import mg.rkmadagascar.gestionautomobile.repository.MediaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class MediaServiceTests {

    @Mock
    private MediaRepository repository;

    @InjectMocks
    private MediaService mediaService;

    @Test
    void createsFacebookVideoWithBase64UrlAndCurrentDate() {
        String url = "https://www.facebook.com/reel/123456789";
        when(repository.save(any(Media.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Media created = mediaService.createVideo(new VideoMediaRequest(url, "Présentation du véhicule"));

        assertEquals(url, new String(Base64.getDecoder().decode(created.getUrl()), StandardCharsets.UTF_8));
        assertEquals(LocalDate.now(), created.getDate());
        assertEquals("Présentation du véhicule", created.getDescription());
    }

    @Test
    void rejectsNonFacebookVideoUrl() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mediaService.createVideo(new VideoMediaRequest(
                        "https://example.com/video", "Présentation du véhicule")));

        assertEquals(400, exception.getStatusCode().value());
    }
}
