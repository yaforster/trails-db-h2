package io.github.yaforster.trails.adapter.h2;

import io.github.yaforster.trails.adapter.h2.artifact.DownloadedFileEntity;
import io.github.yaforster.trails.adapter.h2.artifact.DownloadedFileRepository;
import io.github.yaforster.trails.adapter.h2.user.UserProfileEntity;
import io.github.yaforster.trails.adapter.h2.user.UserProfileRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {"spring.datasource.url=jdbc:h2:mem:h2-binary;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=validate"})
class H2BinaryPersistenceTest {

    @Autowired
    DownloadedFileRepository files;
    @Autowired
    UserProfileRepository profiles;
    @Autowired
    EntityManager entityManager;
    @Autowired
    TransactionTemplate transactions;

    @Test
    @DisplayName("Should Round Trip Binary Downloaded File when Content Contains Zero And High Bytes")
    void shouldRoundTripBinaryDownloadedFile_whenContentContainsZeroAndHighBytes() {
        byte[] content = {0, (byte) 0xFF, 42};
        Long fileId = transactions.execute(status -> {
            DownloadedFileEntity stored = files.saveAndFlush(new DownloadedFileEntity(null, 1L, "proof.bin", content));
            entityManager.clear();
            return stored.getId();
        });

        byte[] reloaded = transactions.execute(status -> files.findById(fileId)
                                                              .orElseThrow()
                                                              .getContent());
        assertThat(reloaded).containsExactly(content);
    }

    @Test
    @DisplayName("Should Round Trip Profile Picture when Uuid Uses Char Mapping")
    void shouldRoundTripProfilePicture_whenUuidUsesCharMapping() {
        UUID userId = UUID.randomUUID();
        UserProfileEntity profile = new UserProfileEntity().setUserId(userId)
                                                           .setProfilePictureContent(new byte[]{0, (byte) 0xE2});
        transactions.executeWithoutResult(status -> {
            profiles.saveAndFlush(profile);
            entityManager.clear();
        });

        byte[] reloaded = transactions.execute(status -> profiles.findById(userId)
                                                                 .orElseThrow()
                                                                 .getProfilePictureContent());
        assertThat(reloaded).containsExactly(0, (byte) 0xE2);
    }

}
