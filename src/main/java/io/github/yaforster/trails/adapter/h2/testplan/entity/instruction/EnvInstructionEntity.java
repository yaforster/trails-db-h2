package io.github.yaforster.trails.adapter.h2.testplan.entity.instruction;

import jakarta.persistence.Lob;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@DiscriminatorValue("SYSTEM_VAR")
@AllArgsConstructor
@NoArgsConstructor
@Getter
public class EnvInstructionEntity extends ValueComputationInstructionEntity {

    private String variableName;
    @Lob
    private String defaultValue;

}
