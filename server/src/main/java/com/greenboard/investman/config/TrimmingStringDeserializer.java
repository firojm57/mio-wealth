package com.greenboard.investman.config;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/** Trims every incoming JSON string once. Fields that must keep their spaces opt out with {@code @JsonDeserialize(using = StringDeserializer.class)}. */
class TrimmingStringDeserializer extends StringDeserializer {
    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) {
        String value = super.deserialize(p, ctxt);
        return value == null ? null : value.trim();
    }
}
