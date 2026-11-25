package ca.yorku.eecs4413.estore.controller;

import java.io.IOException;

import org.springframework.boot.jackson.JsonComponent;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;

/**
 * Applies to every text field of every request body: refuses the NUL character, which
 * PostgreSQL cannot store. Without this it would only fail at the database, as a 500.
 * The caller gets the usual 400 for an unreadable body.
 */
@JsonComponent
public class NulRejectingStringDeserializer extends StringDeserializer {

    private static final long serialVersionUID = 1L;

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String text = super.deserialize(parser, context);
        if (text != null && text.indexOf('\0') >= 0) {
            return (String) context.handleWeirdStringValue(String.class, text, "must not contain the NUL character");
        }
        return text;
    }
}
