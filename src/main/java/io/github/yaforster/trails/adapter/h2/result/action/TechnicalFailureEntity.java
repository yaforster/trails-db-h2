package io.github.yaforster.trails.adapter.h2.result.action;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@DiscriminatorValue("3")
public class TechnicalFailureEntity extends ResultEntity {

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "CLOB")
    private String exceptionMessageFromAction;

}
