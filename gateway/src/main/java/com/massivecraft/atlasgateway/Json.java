package com.massivecraft.atlasgateway;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class Json {

    static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    private Json() {
    }

    static JsonObject parse(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        ApiError.require(Arrays.equals(bytes, text.getBytes(StandardCharsets.UTF_8)));
        try {
            JsonReader reader = new JsonReader(new StringReader(text));
            reader.setNestingLimit(16);
            JsonObject result = GSON.fromJson(reader, JsonObject.class);
            ApiError.require(result != null && reader.peek() == JsonToken.END_DOCUMENT);
            return result;
        } catch (JsonParseException | java.io.IOException | IllegalStateException failure) {
            throw new ApiError(400, "Invalid JSON");
        }
    }

    static String string(JsonObject body, String name, int limit) {
        JsonElement field = body.get(name);
        ApiError.require(field != null && field.isJsonPrimitive() && field.getAsJsonPrimitive().isString());
        String text = field.getAsString();
        ApiError.require(text.length() <= limit && !text.isBlank() && text.chars().noneMatch(Character::isISOControl));
        return text;
    }

    static int number(JsonObject body, String name, int fallback, int max) {
        if (!body.has(name)) return fallback;
        JsonElement value = body.get(name);
        ApiError.require(value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                && value.getAsString().matches("[0-9]{1,8}"));
        int result = value.getAsInt();
        ApiError.require(result <= max);
        return result;
    }

    static byte[] bytes(Object object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }
}
