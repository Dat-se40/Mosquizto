package com.example.mosquizto.Network.itf;

import com.example.mosquizto.Dto.response.ApiResponse;
import com.example.mosquizto.Dto.response.GiftResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import com.google.gson.JsonObject;

public interface GiftApi {
    @GET("gift")
    Call<ApiResponse<GiftResponse>> getGift();

    @GET("v3/api-docs")
    Call<JsonObject> getApiDocs();
}
