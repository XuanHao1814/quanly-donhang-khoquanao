package com.example.quanlydonhang.api;

import android.util.Log;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.SocketTimeoutException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Nhan ket qua mot lan goi API. Chi can viet hai ham: onSuccess va onError.
 * Ket qua duoc tra ve tren luong giao dien nen cap nhat man hinh truc tiep duoc.
 * onError(0, ...) nghia la khong ket noi duoc may chu; so khac 0 la ma HTTP may chu tra ve.
 */
public abstract class ApiCallback<T> implements Callback<T> {

    public static final String TAG = "QuanLyApi";

    /** body co the la null neu may chu tra ve thanh cong nhung khong co noi dung. */
    public abstract void onSuccess(T body);

    public abstract void onError(int httpCode, String message);

    @Override
    public void onResponse(Call<T> call, Response<T> response) {
        if (response.isSuccessful()) {
            onSuccess(response.body());
        } else {
            onError(response.code(), errorMessage(response));
        }
    }

    @Override
    public void onFailure(Call<T> call, Throwable t) {
        if (call.isCanceled()) {
            return; // Da huy chu dong (vi du dong man hinh), khong bao loi
        }
        // Chi ghi loai loi va thong bao, khong ghi noi dung yeu cau.
        Log.w(TAG, "Loi mang: " + t);
        String detail = t.getMessage() == null ? "" : t.getMessage();
        boolean connectTimeout = t instanceof SocketTimeoutException
                && detail.contains("failed to connect");
        if (t instanceof SocketTimeoutException && !connectTimeout) {
            // Da ket noi duoc nhung cho phan hoi qua lau.
            onError(0, "Máy chủ phản hồi quá chậm. Vui lòng thử lại.");
        } else {
            onError(0, "Không kết nối được máy chủ. Hãy kiểm tra máy chủ quanly-api đang chạy.");
        }
    }

    /** Uu tien cau thong bao may chu gui kem (truong "message"), neu khong co thi dung cau mac dinh. */
    private static String errorMessage(Response<?> response) {
        String fromServer = readServerMessage(response);
        if (fromServer != null) {
            return fromServer;
        }
        switch (response.code()) {
            case 400:
                return "Dữ liệu gửi lên không hợp lệ.";
            case 401:
                return "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.";
            case 403:
                return "Bạn không có quyền thực hiện thao tác này.";
            case 404:
                return "Không tìm thấy dữ liệu yêu cầu.";
            case 409:
                return "Dữ liệu bị trùng hoặc xung đột với dữ liệu hiện có.";
            default:
                if (response.code() >= 500) {
                    return "Máy chủ gặp lỗi. Vui lòng thử lại sau.";
                }
                return "Có lỗi xảy ra (mã " + response.code() + ").";
        }
    }

    private static String readServerMessage(Response<?> response) {
        ResponseBody errorBody = response.errorBody();
        if (errorBody == null) {
            return null;
        }
        try {
            JsonElement root = JsonParser.parseString(errorBody.string());
            if (root.isJsonObject()) {
                JsonObject obj = root.getAsJsonObject();
                JsonElement message = obj.get("message");
                if (message != null && message.isJsonPrimitive()) {
                    String text = message.getAsString().trim();
                    if (!text.isEmpty()) {
                        return text;
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            // Khong doc duoc noi dung loi: dung cau thong bao mac dinh theo ma HTTP.
        }
        return null;
    }
}