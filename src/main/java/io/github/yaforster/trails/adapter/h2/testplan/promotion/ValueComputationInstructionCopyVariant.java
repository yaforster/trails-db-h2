package io.github.yaforster.trails.adapter.h2.testplan.promotion;

import io.github.yaforster.trails.adapter.h2.testplan.entity.instruction.ValueComputationInstructionEntity;

public interface ValueComputationInstructionCopyVariant {

    Class<? extends ValueComputationInstructionEntity> instructionType();

    ValueComputationInstructionEntity copy(ValueComputationInstructionEntity instruction);

}
