package io.github.yaforster.trails.adapter.h2.testplan.promotion;

import io.github.yaforster.trails.adapter.h2.testplan.entity.ActionDetailsEntity;
import io.github.yaforster.trails.adapter.h2.testplan.entity.details.ElementValueCheckDetailsEntity;
import io.github.yaforster.trails.adapter.h2.testplan.entity.instruction.ValueComputationInstructionEntity;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class ElementValueCheckDetailsCopyVariant extends AbstractActionDetailsCopyVariant<ElementValueCheckDetailsEntity> {

    ElementValueCheckDetailsCopyVariant() {
        super(ElementValueCheckDetailsEntity.class);
    }

    @Override
    protected Optional<ActionDetailsEntity> copyDetails(ElementValueCheckDetailsEntity details,
            ActionDetailsCopyContext context) {
        return context.targetElementId(details.getElementID()).map(targetElementId -> {
            ValueComputationInstructionEntity instruction = context.copyValueComputation(details.getValueComputation());
            return new ElementValueCheckDetailsEntity(targetElementId, details.getValueSource(), details.getValueName(),
                    instruction);
        });
    }

}
