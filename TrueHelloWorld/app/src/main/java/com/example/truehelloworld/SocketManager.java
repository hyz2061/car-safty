package com.example.truehelloworld;

import android.graphics.Bitmap;
import android.os.Build;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URISyntaxException;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

/**
 * Socket.IO 管理类
 * 负责与后端服务器通信，发送摄像头图像
 */
public class SocketManager {
    private static final String TAG = "SocketManager";

    // 单例实例
    private static SocketManager instance;

    // Socket 连接
    private Socket socket;

    // 服务器地址（默认）
    private String serverUrl = "http://10.0.2.2:5001"; // Android 模拟器访问本机

    // 连接状态
    private boolean isConnected = false;

    // 连接监听器
    private ConnectionListener connectionListener;

    /**
     * 获取单例实例
     */
    public static synchronized SocketManager getInstance() {
        if (instance == null) {
            instance = new SocketManager();
        }
        return instance;
    }

    private SocketManager() {
        // 私有构造函数
    }

    /**
     * 设置服务器地址
     * @param url 服务器地址，如 "http://192.168.1.100:5001"
     */
    public void setServerUrl(String url) {
        this.serverUrl = url;
    }

    /**
     * 连接到服务器
     */
    public void connect() {
        if (socket != null && socket.connected()) {
            Log.d(TAG, "已经连接到服务器");
            return;
        }

        try {
            IO.Options options = new IO.Options();
            options.forceNew = true;
            options.reconnection = true;
            options.reconnectionAttempts = 5;
            options.reconnectionDelay = 1000;
            options.timeout = 10000;

            socket = IO.socket(serverUrl, options);

            // 连接事件
            socket.on(Socket.EVENT_CONNECT, args -> {
                Log.d(TAG, "已连接到服务器: " + serverUrl);
                isConnected = true;

                // 发送 Android 设备信息
                try {
                    JSONObject deviceInfo = new JSONObject();
                    deviceInfo.put("device", Build.MODEL);
                    deviceInfo.put("manufacturer", Build.MANUFACTURER);
                    deviceInfo.put("android_version", Build.VERSION.RELEASE);
                    socket.emit("android_connect", deviceInfo);
                } catch (JSONException e) {
                    Log.e(TAG, "发送设备信息失败", e);
                }

                if (connectionListener != null) {
                    connectionListener.onConnected();
                }
            });

            // 断开连接事件
            socket.on(Socket.EVENT_DISCONNECT, args -> {
                Log.d(TAG, "与服务器断开连接");
                isConnected = false;
                if (connectionListener != null) {
                    connectionListener.onDisconnected();
                }
            });

            // 连接错误事件
            socket.on(Socket.EVENT_CONNECT_ERROR, args -> {
                Log.e(TAG, "连接错误: " + (args.length > 0 ? args[0].toString() : "未知错误"));
                isConnected = false;
                if (connectionListener != null) {
                    connectionListener.onError("连接错误: " + (args.length > 0 ? args[0].toString() : "未知错误"));
                }
            });

            // 连接
            socket.connect();
            Log.d(TAG, "正在连接到服务器: " + serverUrl);

        } catch (URISyntaxException e) {
            Log.e(TAG, "无效的服务器地址", e);
            if (connectionListener != null) {
                connectionListener.onError("无效的服务器地址: " + serverUrl);
            }
        }
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        if (socket != null) {
            socket.disconnect();
            socket.off();
            socket = null;
            isConnected = false;
            Log.d(TAG, "已断开与服务器的连接");
        }
    }

    /**
     * 发送单个摄像头帧
     * @param bitmap 图像
     * @param cameraType 摄像头类型: "special" 或 "normal"
     */
    public void sendFrame(Bitmap bitmap, String cameraType) {
        if (!isConnected || socket == null) {
            Log.w(TAG, "未连接到服务器，无法发送帧");
            return;
        }

        try {
            // Bitmap 转 Base64
            String base64Image = bitmapToBase64(bitmap);

            JSONObject data = new JSONObject();
            data.put("camera_type", cameraType);
            data.put("image", "data:image/jpeg;base64," + base64Image);

            socket.emit("android_frame", data);
            Log.d(TAG, "已发送 " + cameraType + " 摄像头帧");

        } catch (JSONException e) {
            Log.e(TAG, "发送帧失败", e);
        }
    }

    /**
     * 发送多个摄像头帧
     * @param frames 帧数组，每个元素包含 bitmap, cameraType, cameraId
     */
    public void sendMultiFrames(FrameData[] frames) {
        if (!isConnected || socket == null) {
            Log.w(TAG, "未连接到服务器，无法发送帧");
            return;
        }

        try {
            JSONArray framesArray = new JSONArray();

            for (FrameData frame : frames) {
                JSONObject frameObj = new JSONObject();
                frameObj.put("camera_type", frame.cameraType);
                frameObj.put("camera_id", frame.cameraId);
                frameObj.put("image", "data:image/jpeg;base64," + bitmapToBase64(frame.bitmap));
                framesArray.put(frameObj);
            }

            JSONObject data = new JSONObject();
            data.put("frames", framesArray);

            socket.emit("android_multi_frame", data);
            Log.d(TAG, "已发送 " + frames.length + " 个摄像头帧");

        } catch (JSONException e) {
            Log.e(TAG, "发送多帧失败", e);
        }
    }

    /**
     * Bitmap 转 Base64 字符串
     */
    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
        byte[] imageBytes = baos.toByteArray();
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP);
    }

    /**
     * 是否已连接
     */
    public boolean isConnected() {
        return isConnected;
    }

    /**
     * 设置连接监听器
     */
    public void setConnectionListener(ConnectionListener listener) {
        this.connectionListener = listener;
    }

    /**
     * 连接监听器接口
     */
    public interface ConnectionListener {
        void onConnected();
        void onDisconnected();
        void onError(String message);
    }

    /**
     * 帧数据类
     */
    public static class FrameData {
        public Bitmap bitmap;
        public String cameraType; // "special" 或 "normal"
        public String cameraId;

        public FrameData(Bitmap bitmap, String cameraType, String cameraId) {
            this.bitmap = bitmap;
            this.cameraType = cameraType;
            this.cameraId = cameraId;
        }
    }
}
