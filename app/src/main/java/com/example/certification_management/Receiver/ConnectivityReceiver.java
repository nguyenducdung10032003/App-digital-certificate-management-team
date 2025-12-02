package com.example.certification_management.Receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;
import android.widget.Toast;

import com.example.certification_management.Utils.NetworkUtil;

/**
 * BroadcastReceiver để lắng nghe thay đổi kết nối mạng
 * Hiển thị thông báo khi mất hoặc có lại kết nối
 * 
 * Author: Phúc
 * Feature: Set Expiration Reminders - Network Monitoring
 */
public class ConnectivityReceiver extends BroadcastReceiver {

    private static final String TAG = "ConnectivityReceiver";
    private static ConnectivityListener listener;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        // Kiểm tra action
        if (!ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) {
            return;
        }

        boolean isConnected = NetworkUtil.isNetworkAvailable(context);
        String connectionType = NetworkUtil.getConnectionType(context);

        Log.d(TAG, "Network status changed: " + (isConnected ? "Connected (" + connectionType + ")" : "Disconnected"));

        // Hiển thị Toast cho user
        if (isConnected) {
            Toast.makeText(context, 
                "✅ Internet connected (" + connectionType + ")", 
                Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, 
                "⚠️ No internet connection! Reminders will still work offline.", 
                Toast.LENGTH_LONG).show();
        }

        // Thông báo cho listener (nếu có)
        if (listener != null) {
            listener.onNetworkConnectionChanged(isConnected, connectionType);
        }
    }

    /**
     * Interface để activity/fragment có thể lắng nghe thay đổi network
     */
    public interface ConnectivityListener {
        void onNetworkConnectionChanged(boolean isConnected, String connectionType);
    }

    /**
     * Đăng ký listener
     */
    public static void setConnectivityListener(ConnectivityListener connectivityListener) {
        listener = connectivityListener;
    }

    /**
     * Hủy đăng ký listener
     */
    public static void removeConnectivityListener() {
        listener = null;
    }
}
