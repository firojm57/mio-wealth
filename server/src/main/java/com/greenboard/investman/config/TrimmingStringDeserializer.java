package com.greenboard.investman.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;

import java.io.IOException;

/** Trims every incoming JSON string once. Fields that must keep their spaces opt out with {@code @JsonDeserialize(using = StringDeserializer.class)}. */
class TrimmingStringDeserializer extends StringDeserializer {
    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = super.deserialize(p, ctxt);
        return value == null ? null : value.trim();
    }
}
