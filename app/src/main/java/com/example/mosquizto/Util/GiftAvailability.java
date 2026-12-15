package com.example.mosquizto.Util;

import com.google.gson.JsonObject;

public final class GiftAvailability {
    private GiftAvailability() {}

    public static boolean isMissingFromSchema(JsonObject schema) {
        return schema != null && schema.has("openapi") && schema.has("paths")
                && schema.get("paths").isJsonObject()
                && !schema.getAsJsonObject("paths").has("/gift");
    }
}
