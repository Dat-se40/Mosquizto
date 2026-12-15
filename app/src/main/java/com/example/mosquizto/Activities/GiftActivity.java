package com.example.mosquizto.Activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.gson.JsonObject;
import com.example.mosquizto.R;
import com.example.mosquizto.Dto.response.ApiResponse;
import com.example.mosquizto.Dto.response.GiftResponse;
import com.example.mosquizto.Network.itf.GiftApi;
import com.example.mosquizto.Util.GiftAvailability;
import javax.inject.Inject;
import dagger.hilt.android.AndroidEntryPoint;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

@AndroidEntryPoint
public class GiftActivity extends AppCompatActivity {
    @Inject Retrofit retrofit;
    private Call<ApiResponse<GiftResponse>> request;
    private Call<JsonObject> capabilityRequest;
    private TextView title;
    private TextView message;
    private TextView items;
    private Button retry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gift);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (view, insets) -> {
            var bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        title = findViewById(R.id.gift_title);
        message = findViewById(R.id.gift_message);
        items = findViewById(R.id.gift_items);
        retry = findViewById(R.id.gift_retry);
        findViewById(R.id.gift_back).setOnClickListener(v -> finish());
        retry.setOnClickListener(v -> loadGift());
        loadGift();
    }

    private void loadGift() {
        retry.setEnabled(false);
        title.setText(R.string.gift_loading);
        message.setText("");
        items.setText("");
        request = retrofit.create(GiftApi.class).getGift();
        request.enqueue(new Callback<ApiResponse<GiftResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<GiftResponse>> call,
                                   Response<ApiResponse<GiftResponse>> response) {
                if (isFinishing() || isDestroyed()) return;
                retry.setEnabled(true);
                if (response.code() == 404 || response.code() == 501) {
                    showState(R.string.gift_coming_soon, R.string.gift_coming_soon_message);
                } else if (response.code() == 401 || response.code() == 403) {
                    showState(R.string.gift_sign_in, R.string.gift_sign_in_message);
                } else if (response.code() == 500) {
                    // Older servers wrap unknown routes as 500. Confirm absence in OpenAPI
                    // rather than treating a real gift server failure as "coming soon".
                    checkAvailability();
                } else if (!response.isSuccessful()) {
                    showState(R.string.gift_error, R.string.gift_error_message);
                } else {
                    ApiResponse<GiftResponse> body = response.body();
                    GiftResponse gift = body == null ? null : body.getData();
                    if (body == null || body.getStatus() != 200 || gift == null || !gift.isSupported()) {
                        showState(R.string.gift_update, R.string.gift_update_message);
                        return;
                    }
                    title.setText(gift.getTitle());
                    message.setText(gift.getMessage());
                    items.setText("• " + android.text.TextUtils.join("\n\n• ", gift.getItems()));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<GiftResponse>> call, Throwable error) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                retry.setEnabled(true);
                showState(R.string.gift_error, R.string.gift_error_message);
            }
        });
    }

    private void checkAvailability() {
        retry.setEnabled(false);
        capabilityRequest = retrofit.create(GiftApi.class).getApiDocs();
        capabilityRequest.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (isFinishing() || isDestroyed()) return;
                retry.setEnabled(true);
                JsonObject schema = response.body();
                if (response.isSuccessful() && GiftAvailability.isMissingFromSchema(schema)) {
                    showState(R.string.gift_coming_soon, R.string.gift_coming_soon_message);
                } else {
                    showState(R.string.gift_error, R.string.gift_error_message);
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable error) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                retry.setEnabled(true);
                showState(R.string.gift_error, R.string.gift_error_message);
            }
        });
    }

    private void showState(int titleId, int messageId) {
        title.setText(titleId);
        message.setText(messageId);
        items.setText("");
    }

    @Override
    protected void onDestroy() {
        if (request != null) request.cancel();
        if (capabilityRequest != null) capabilityRequest.cancel();
        super.onDestroy();
    }
}
