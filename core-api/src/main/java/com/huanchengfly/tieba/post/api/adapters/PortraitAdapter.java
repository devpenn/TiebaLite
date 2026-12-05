package com.huanchengfly.tieba.post.api.adapters;

import androidx.annotation.NonNull;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;

public class PortraitAdapter implements JsonDeserializer<String> {
    @Override
    public String deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        return getAvatarUrl(getNonNullString(json));
    }

    private static String getAvatarUrl(String portrait) {
        if (portrait == null || portrait.isEmpty()) return "";
        return portrait.startsWith("http://") || portrait.startsWith("https://")
                ? portrait
                : "http://tb.himg.baidu.com/sys/portrait/item/" + portrait;
    }

    @NonNull
    private String getNonNullString(JsonElement jsonElement) {
        return jsonElement != null && !jsonElement.isJsonNull() ? jsonElement.getAsString() : "";
    }
}
