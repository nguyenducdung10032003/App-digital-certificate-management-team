package com.example.certification_management.Utils;
import android.util.Log;

import okhttp3.*;
import java.io.IOException;

public class SupabaseClient {
    private static final String SUPABASE_URL = "https://nheuqxividjrgciiwxvq.supabase.co";
    private static final String SUPABASE_API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im5oZXVxeGl2aWRqcmdjaWl3eHZxIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjE0NTM0OTAsImV4cCI6MjA3NzAyOTQ5MH0.p6sJ9Ih6jjzHa0FHb0gOPdSVn0BIp0d-wioG3HIOxUo";
    private static final String STORAGE_BUCKET = "certificates";

    private OkHttpClient client;
    private static SupabaseClient instance;

    private SupabaseClient() {
        client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    public static SupabaseClient getInstance() {
        if (instance == null) {
            instance = new SupabaseClient();
        }
        return instance;
    }

    public void uploadFile(byte[] fileData, String fileName, SupabaseUploadCallback callback) {
        try {
            // Validate inputs
            if (fileData == null || fileData.length == 0) {
                callback.onError(new Exception("File data is empty"));
                return;
            }

            if (fileName == null || fileName.trim().isEmpty()) {
                callback.onError(new Exception("File name is required"));
                return;
            }

            // URL for Supabase Storage API
            String uploadUrl = SUPABASE_URL + "/storage/v1/object/" + STORAGE_BUCKET + "/" + fileName;

            Log.d("SupabaseUpload", "=== UPLOAD DEBUG ===");
            Log.d("SupabaseUpload", "URL: " + uploadUrl);
            Log.d("SupabaseUpload", "File: " + fileName);
            Log.d("SupabaseUpload", "Size: " + fileData.length + " bytes");

            // Create multipart form data - EXACT format Supabase expects
            RequestBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", fileName,
                            RequestBody.create(fileData, MediaType.parse("application/octet-stream")))
                    .build();

            // Build request
            Request request = new Request.Builder()
                    .url(uploadUrl)
                    .addHeader("Authorization", "Bearer " + SUPABASE_API_KEY)
                    // Let OkHttp set Content-Type for multipart
                    .addHeader("X-Client-Info", "android-app/1.0")
                    .post(requestBody)
                    .build();

            // Execute request
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e("SupabaseUpload", "Network failure: " + e.getMessage());
                    callback.onError(new Exception("Network error: " + e.getMessage()));
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String responseBody = response.body() != null ? response.body().string() : "No response body";

                    Log.d("SupabaseUpload", "=== RESPONSE DEBUG ===");
                    Log.d("SupabaseUpload", "Status: " + response.code());
                    Log.d("SupabaseUpload", "Body: " + responseBody);
                    Log.d("SupabaseUpload", "Headers: " + response.headers());

                    if (response.isSuccessful()) {
                        // Construct public URL
                        String publicUrl = SUPABASE_URL + "/storage/v1/object/public/" + STORAGE_BUCKET + "/" + fileName;
                        Log.i("SupabaseUpload", "Upload successful: " + publicUrl);
                        callback.onSuccess(publicUrl);
                    } else {
                        String detailedError = parseSupabaseError(response.code(), responseBody);
                        Log.e("SupabaseUpload", "Upload failed: " + detailedError);
                        callback.onError(new Exception(detailedError));
                    }
                }
            });

        } catch (Exception e) {
            Log.e("SupabaseUpload", "Upload process error", e);
            callback.onError(new Exception("Upload process error: " + e.getMessage()));
        }
    }

    private String parseSupabaseError(int code, String responseBody) {
        Log.d("ErrorParse", "Raw error: " + responseBody);

        if (responseBody.contains("Bucket not found")) {
            return "Storage bucket 'certificates' not found. Please create it in Supabase dashboard.";
        } else if (responseBody.contains("not allowed to upload")) {
            return "Permission denied. Check storage policies in Supabase.";
        } else if (responseBody.contains("invalid file size")) {
            return "File size too large or invalid.";
        } else if (responseBody.contains("duplicate")) {
            return "File with this name already exists.";
        } else {
            return "Upload failed (" + code + "): " + responseBody;
        }
    }

    public interface SupabaseUploadCallback {
        void onSuccess(String fileUrl);
        void onError(Exception e);
    }
}