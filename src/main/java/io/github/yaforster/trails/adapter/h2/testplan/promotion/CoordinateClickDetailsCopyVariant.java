package io.github.yaforster.trails.adapter.h2.testplan.promotion;

import io.github.yaforster.trails.adapter.h2.testplan.entity.ActionDetailsEntity;
import io.github.yaforster.trails.adapter.h2.testplan.entity.details.CoordinateClickDetailsEntity;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class CoordinateClickDetailsCopyVariant extends AbstractActionDetailsCopyVariant<CoordinateClickDetailsEntity> {

    CoordinateClickDetailsCopyVariant() {
        super(CoordinateClickDetailsEntity.class);
    }

    @Override
    protected Optional<ActionDetailsEntity> copyDetails(CoordinateClickDetailsEntity details,
            ActionDetailsCopyContext context) {
        return Optional.of(new CoordinateClickDetailsEntity(details.getXCoordinate(), details.getYCoordinate()));
    }

}
