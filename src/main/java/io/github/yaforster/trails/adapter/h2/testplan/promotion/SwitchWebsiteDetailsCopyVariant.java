package io.github.yaforster.trails.adapter.h2.testplan.promotion;

import io.github.yaforster.trails.adapter.h2.testplan.entity.ActionDetailsEntity;
import io.github.yaforster.trails.adapter.h2.testplan.entity.details.SwitchWebsiteDetailsEntity;
import io.github.yaforster.trails.adapter.h2.testplan.entity.instruction.ValueComputationInstructionEntity;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class SwitchWebsiteDetailsCopyVariant extends AbstractActionDetailsCopyVariant<SwitchWebsiteDetailsEntity> {

    SwitchWebsiteDetailsCopyVariant() {
        super(SwitchWebsiteDetailsEntity.class);
    }

    @Override
    protected Optional<ActionDetailsEntity> copyDetails(SwitchWebsiteDetailsEntity details,
            ActionDetailsCopyContext context) {
        ValueComputationInstructionEntity instruction = context.copyValueComputation(details.getValueComputation());
        SwitchWebsiteDetailsEntity copy = new SwitchWebsiteDetailsEntity(instruction);
        return Optional.of(copy);
    }

}
