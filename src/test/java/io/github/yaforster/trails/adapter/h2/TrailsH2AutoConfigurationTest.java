package io.github.yaforster.trails.adapter.h2;

import io.github.yaforster.trails.sdk.composition.TrailsPersistenceRegistration;
import io.github.yaforster.trails.sdk.composition.TrailsCompositionValidator;
import io.github.yaforster.trails.sdk.composition.AdapterId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.List;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:h2-adapter-registration;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate"})
class TrailsH2AutoConfigurationTest {

    @Autowired
    private TrailsPersistenceRegistration persistenceRegistration;

    @Test
    @DisplayName("Should Register The H2 Adapter Identifier")
    void shouldRegisterTheH2AdapterIdentifier() {
        assertThat(persistenceRegistration.adapterId()
                                          .value()).isEqualTo("h2");
    }

    @Test
    @DisplayName("Should Register Every Required Persistence Port")
    void shouldRegisterEveryRequiredPersistencePort() {
        assertThat(persistenceRegistration.ports()).hasNoNullFieldsOrProperties();
    }

    @Test
    @DisplayName("Should Reject Duplicate Persistence when Another Sdk Provider Is Present")
    void shouldRejectDuplicatePersistence_whenAnotherSdkProviderIsPresent() {
        TrailsPersistenceRegistration customerProvider = new TrailsPersistenceRegistration(new AdapterId("customer"),
                persistenceRegistration.ports());

        assertThatThrownBy(() -> TrailsCompositionValidator.validate(List.of(persistenceRegistration,
                customerProvider), List.of(), List.of(), List.of(),
                List.of())).isInstanceOf(IllegalStateException.class)
                           .hasMessageContaining("exactly one persistence registration is required, found 2");
    }

}
