package com.example.truehelloworld;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

/**
 * 智驾护航 - Android 摄像头客户端
 * 支持连接服务器并推送摄像头画面
 */
public class MainActivity extends AppCompatActivity {
    private static final int MY_PERMISSIONS_REQUEST_CAMERA = 100;

    // 摄像头管理
    private MultiCameraCapture multiCameraCapture;
    private SpecialCameraCapture mSpecialCameraCapture;

    // UI 控件
    private EditText serverUrlInput;
    private Button connectButton;
    private Button disconnectButton;
    private TextView connectionStatus;
    private Button captureButton;
    private Button streamButton;
    private Button allButton;
    private Button allStreamButton;

    // 推流状态
    private boolean isStreaming = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化 UI 控件
        initViews();

        // 初始化摄像头
        initCameras();

        // 设置 Socket 连接监听
        setupSocketListener();

        // 检查权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    MY_PERMISSIONS_REQUEST_CAMERA);
        } else {
            setupButtons();
        }
    }

    private void initViews() {
        serverUrlInput = findViewById(R.id.server_url_input);
        connectButton = findViewById(R.id.connect_button);
        disconnectButton = findViewById(R.id.disconnect_button);
        connectionStatus = findViewById(R.id.connection_status);
        captureButton = findViewById(R.id.capture_button);
        streamButton = findViewById(R.id.stream_button);
        allButton = findViewById(R.id.all_button);
        allStreamButton = findViewById(R.id.all_stream_button);
    }

    private void initCameras() {
        multiCameraCapture = new MultiCameraCapture(this);
        mSpecialCameraCapture = new SpecialCameraCapture(this);
        mSpecialCameraCapture.setPseudoColorMode(SpecialCameraCapture.PseudoColorMode.ORIGINAL_RGB);
    }

    private void setupSocketListener() {
        SocketManager.getInstance().setConnectionListener(new SocketManager.ConnectionListener() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    connectionStatus.setText("状态: 已连接");
                    connectionStatus.setTextColor(getColor(android.R.color.holo_green_dark));
                    connectButton.setEnabled(false);
                    disconnectButton.setEnabled(true);
                    Toast.makeText(MainActivity.this, "已连接到服务器", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onDisconnected() {
                runOnUiThread(() -> {
                    connectionStatus.setText("状态: 未连接");
                    connectionStatus.setTextColor(getColor(android.R.color.holo_red_dark));
                    connectButton.setEnabled(true);
                    disconnectButton.setEnabled(false);
                    isStreaming = false;
                    streamButton.setText("开始推流");
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    connectionStatus.setText("状态: 连接错误");
                    connectionStatus.setTextColor(getColor(android.R.color.holo_red_dark));
                    connectButton.setEnabled(true);
                    disconnectButton.setEnabled(false);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == MY_PERMISSIONS_REQUEST_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setupButtons();
            } else {
                Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setupButtons() {
        // 连接服务器按钮
        connectButton.setOnClickListener(v -> {
            String serverUrl = serverUrlInput.getText().toString().trim();
            if (serverUrl.isEmpty()) {
                Toast.makeText(this, "请输入服务器地址", Toast.LENGTH_SHORT).show();
                return;
            }
            connectionStatus.setText("状态: 连接中...");
            SocketManager.getInstance().setServerUrl(serverUrl);
            SocketManager.getInstance().connect();
        });

        // 断开连接按钮
        disconnectButton.setOnClickListener(v -> {
            SocketManager.getInstance().disconnect();
            if (isStreaming) {
                mSpecialCameraCapture.stopStreaming();
                isStreaming = false;
                streamButton.setText("开始推流");
            }
        });

        // 特殊摄像头拍照保存
        captureButton.setOnClickListener(v -> {
            mSpecialCameraCapture.setOutputMode(SpecialCameraCapture.OutputMode.SAVE_TO_FILE);
            mSpecialCameraCapture.captureSpecialCamera();
        });

        // 特殊摄像头推流
        streamButton.setOnClickListener(v -> {
            if (!SocketManager.getInstance().isConnected()) {
                Toast.makeText(this, "请先连接服务器", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isStreaming) {
                // 开始推流
                mSpecialCameraCapture.setOutputMode(SpecialCameraCapture.OutputMode.SEND_TO_SERVER);
                mSpecialCameraCapture.startStreaming();
                isStreaming = true;
                streamButton.setText("停止推流");
                Toast.makeText(this, "开始推流...", Toast.LENGTH_SHORT).show();
            } else {
                // 停止推流
                mSpecialCameraCapture.stopStreaming();
                isStreaming = false;
                streamButton.setText("开始推流");
                Toast.makeText(this, "已停止推流", Toast.LENGTH_SHORT).show();
            }
        });

        // 普通摄像头拍照保存
        allButton.setOnClickListener(v -> {
            multiCameraCapture.setOutputMode(MultiCameraCapture.OutputMode.SAVE_TO_FILE);
            multiCameraCapture.captureFromAllCameras();
        });

        // 普通摄像头拍照并推流
        allStreamButton.setOnClickListener(v -> {
            if (!SocketManager.getInstance().isConnected()) {
                Toast.makeText(this, "请先连接服务器", Toast.LENGTH_SHORT).show();
                return;
            }
            multiCameraCapture.setOutputMode(MultiCameraCapture.OutputMode.BOTH);
            multiCameraCapture.captureFromAllCameras();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 释放资源
        if (multiCameraCapture != null) {
            multiCameraCapture.release();
        }
        if (mSpecialCameraCapture != null) {
            mSpecialCameraCapture.closeCamera();
        }
        // 断开 Socket 连接
        SocketManager.getInstance().disconnect();
    }
}
