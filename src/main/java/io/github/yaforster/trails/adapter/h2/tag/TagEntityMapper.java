package io.github.yaforster.trails.adapter.h2.tag;

import io.github.yaforster.trails.core.data.Tag;
import io.github.yaforster.trails.core.data.TagReference;
import io.github.yaforster.trails.core.definition.TagDefinition;
import org.springframework.stereotype.Component;

@Component
public class TagEntityMapper {

    public Tag toDomain(TagEntity entity) {
        return new Tag(entity.getId(), entity.getLabel(), entity.getDescription(), entity.isRetired());
    }

    public TagReference toReference(TagEntity entity) {
        return new TagReference(entity.getId(), entity.getLabel());
    }

    public TagEntity toEntity(TagDefinition definition) {
        TagEntity entity = new TagEntity();
        entity.setLabel(definition.normalizedValue());
        entity.setNormalizedLabel(definition.normalizedLabel());
        entity.setDescription(definition.description());
        return entity;
    }

    public void update(TagEntity entity, TagDefinition definition) {
        entity.setLabel(definition.normalizedValue());
        entity.setNormalizedLabel(definition.normalizedLabel());
        entity.setDescription(definition.description());
    }
}
