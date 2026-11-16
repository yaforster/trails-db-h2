package io.github.yaforster.trails.adapter.h2.testplan.promotion;

import io.github.yaforster.trails.adapter.h2.testplan.entity.ActionDetailsEntity;

import java.util.Optional;

public interface ActionDetailsCopyVariant {

    Class<? extends ActionDetailsEntity> detailsType();

    Optional<ActionDetailsEntity> copy(ActionDetailsEntity details, ActionDetailsCopyContext context);

}
