package com.example.mosquizto;

import com.example.mosquizto.Dto.response.ApiResponse;
import com.example.mosquizto.Dto.response.GiftResponse;
import com.example.mosquizto.Util.GiftAvailability;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import org.junit.Test;
import static org.junit.Assert.*;

public class GiftContractTest {
    private final Gson gson = new Gson();

    @Test
    public void decodesTheBackendGiftEnvelope() {
        ApiResponse<GiftResponse> body = gson.fromJson(
                "{\"status\":200,\"message\":\"Gift is ready\",\"data\":{"
                        + "\"featureVersion\":1,\"title\":\"Quà tặng\",\"message\":\"Xin chào\","
                        + "\"items\":[\"Ôn lại 5 từ\",\"Chúc học vui\"]}}",
                new TypeToken<ApiResponse<GiftResponse>>() {}.getType());
        assertEquals(200, body.getStatus());
        assertTrue(body.getData().isSupported());
        assertEquals("Quà tặng", body.getData().getTitle());
        assertEquals(2, body.getData().getItems().size());
    }

    @Test
    public void newerGiftProtocolRequiresAnAppUpdate() {
        GiftResponse gift = gson.fromJson("{\"featureVersion\":2,\"title\":\"Gift\","
                + "\"message\":\"Hello\",\"items\":[]}", GiftResponse.class);
        assertFalse(gift.isSupported());
    }

    @Test
    public void incompleteGiftCannotCrashTheDisplay() {
        assertFalse(gson.fromJson("{}", GiftResponse.class).isSupported());
        assertFalse(gson.fromJson("{\"featureVersion\":1,\"title\":\"Gift\","
                + "\"message\":\"Hello\",\"items\":[null]}", GiftResponse.class).isSupported());
    }

    @Test
    public void oldBackendWithoutGiftIsComingSoon() {
        assertTrue(GiftAvailability.isMissingFromSchema(JsonParser.parseString(
                "{\"openapi\":\"3.1.0\",\"paths\":{\"/auth/login\":{}}}").getAsJsonObject()));
    }

    @Test
    public void realGiftFailureOrInvalidSchemaIsNotComingSoon() {
        assertFalse(GiftAvailability.isMissingFromSchema(JsonParser.parseString(
                "{\"openapi\":\"3.1.0\",\"paths\":{\"/gift\":{}}}").getAsJsonObject()));
        assertFalse(GiftAvailability.isMissingFromSchema(null));
        assertFalse(GiftAvailability.isMissingFromSchema(JsonParser.parseString(
                "{\"paths\":{}}").getAsJsonObject()));
    }
}
