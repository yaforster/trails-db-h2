package io.github.yaforster.trails.adapter.h2.testplan.entity.instruction;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@DiscriminatorValue("RANDOM")
@AllArgsConstructor
@NoArgsConstructor
@Getter
public class RandomValueInstructionEntity extends ValueComputationInstructionEntity {

    @Lob
    private String prefix;
    private int randomStringLength;
    @Lob
    private String charPool;
    @Lob
    private String suffix;

}
