package com.example.truehelloworld;

import android.content.Context;
import android.graphics.ImageFormat;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.widget.Toast;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

/**
 * 特殊摄像头JPEG格式（256）拍照实现，解决卡顿/卡死问题
 */
public class SpecialCameraJpegCapture {
    private static final String TAG = "SpecialCameraJpeg";
    private static final String CAMERA_ID = "151"; // 你的特殊摄像头ID
    private static final int IMAGE_WIDTH = 640;
    private static final int IMAGE_HEIGHT = 480;
    private static final int CAPTURE_TIMEOUT = 5000; // 捕获超时时间：5秒
    private static final int MSG_CAPTURE_TIMEOUT = 1001; // 超时消息码

    private Context mContext;
    private CameraManager mCameraManager;
    private CameraDevice mCameraDevice;
    private CameraCaptureSession mCaptureSession;
    private ImageReader mImageReader;
    private Handler mBackgroundHandler;
    private HandlerThread mBackgroundThread;
    private Handler mTimeoutHandler; // 超时处理Handler
    private boolean isCaptureCompleted = false; // 捕获是否完成标记

    public SpecialCameraJpegCapture(Context context) {
        mContext = context;
        mCameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        // 初始化超时Handler
        mTimeoutHandler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                if (msg.what == MSG_CAPTURE_TIMEOUT && !isCaptureCompleted) {
                    // 捕获超时，强制释放资源
                    Log.e(TAG, "JPEG捕获超时，强制释放资源");
                    Toast.makeText(mContext, "拍照超时", Toast.LENGTH_SHORT).show();
                    closeCamera();
                }
            }
        };
    }

    /**
     * 启动JPEG格式拍照
     */
    public void captureJpeg() {
        // 重置捕获标记
        isCaptureCompleted = false;
        // 1. 检查摄像头是否存在
        try {
            String[] cameraIds = mCameraManager.getCameraIdList();
            if (!Arrays.asList(cameraIds).contains(CAMERA_ID)) {
                Toast.makeText(mContext, "未找到特殊摄像头：" + CAMERA_ID, Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (CameraAccessException e) {
            Log.e(TAG, "获取摄像头列表失败", e);
            return;
        }

        // 2. 启动后台线程
        startBackgroundThread();
        // 3. 初始化ImageReader为JPEG格式（256）
        initJpegImageReader();
        // 4. 打开摄像头
        openCamera();
        // 5. 发送超时消息
        mTimeoutHandler.sendEmptyMessageDelayed(MSG_CAPTURE_TIMEOUT, CAPTURE_TIMEOUT);
    }

    /**
     * 初始化JPEG格式的ImageReader，增加缓冲区避免数据溢出
     */
    private void initJpegImageReader() {
        try {
            CameraCharacteristics characteristics = mCameraManager.getCameraCharacteristics(CAMERA_ID);
            StreamConfigurationMap map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map != null) {
                for (int format : map.getOutputFormats()) {
                    Size[] sizes = map.getOutputSizes(format);
                    Log.d(TAG, "特殊摄像头支持格式：" + format + "，尺寸：" + Arrays.toString(sizes));
                }
            }
        } catch (CameraAccessException e) {
            Log.e(TAG, "获取摄像头特性失败", e);
        }

        // 关键：格式设为JPEG（256），缓冲区数量设为2（避免数据溢出）
        mImageReader = ImageReader.newInstance(IMAGE_WIDTH, IMAGE_HEIGHT, ImageFormat.JPEG, 2);
        mImageReader.setOnImageAvailableListener(reader -> {
            // 捕获到JPEG数据，立即处理
            try (Image image = reader.acquireNextImage()) {
                if (image != null) {
                    isCaptureCompleted = true; // 标记捕获完成
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT); // 移除超时消息
                    Log.d(TAG, "捕获到JPEG格式数据，开始保存");
                    saveJpegImage(image); // 直接保存JPEG数据
                    closeCamera(); // 释放资源
                }
            }
        }, mBackgroundHandler);
    }

    /**
     * 打开特殊摄像头，使用静态拍照的参数配置
     */
    private void openCamera() {
        try {
            mCameraManager.openCamera(CAMERA_ID, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(@NonNull CameraDevice camera) {
                    mCameraDevice = camera;
                    Log.d(TAG, "特殊摄像头 " + CAMERA_ID + " 打开成功");
                    // 打开后立即创建捕获会话
                    createJpegCaptureSession();
                }

                @Override
                public void onDisconnected(@NonNull CameraDevice camera) {
                    camera.close();
                    mCameraDevice = null;
                    isCaptureCompleted = true;
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                }

                @Override
                public void onError(@NonNull CameraDevice camera, int error) {
                    camera.close();
                    mCameraDevice = null;
                    isCaptureCompleted = true;
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                    Log.e(TAG, "特殊摄像头打开失败，错误码：" + error);
                    Toast.makeText(mContext, "摄像头打开失败：" + error, Toast.LENGTH_SHORT).show();
                }
            }, mBackgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "打开特殊摄像头异常", e);
            isCaptureCompleted = true;
            mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
        }
    }

    /**
     * 创建JPEG静态拍照的捕获会话，使用TEMPLATE_STILL_CAPTURE模板
     */
    private void createJpegCaptureSession() {
        try {
            Surface jpegSurface = mImageReader.getSurface();
            // 关键：使用静态拍照模板（TEMPLATE_STILL_CAPTURE），适配JPEG编码
            CaptureRequest.Builder captureBuilder = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            captureBuilder.addTarget(jpegSurface);

            // 简化捕获参数，减少硬件压力（关闭非必要功能）
            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF); // 关闭自动对焦
            captureBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF); // 关闭自动曝光
            captureBuilder.set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF); // 关闭自动白平衡

            // 设置JPEG压缩质量（0-100）
            captureBuilder.set(CaptureRequest.JPEG_QUALITY, (byte) 80);
            // 禁用JPEG缩略图（减少编码压力）
            captureBuilder.set(CaptureRequest.JPEG_THUMBNAIL_QUALITY, (byte) 0);

            // 创建捕获会话（使用单Surface，减少资源占用）
            mCameraDevice.createCaptureSession(Collections.singletonList(jpegSurface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    mCaptureSession = session;
                    try {
                        // 发送单次JPEG捕获请求
                        session.capture(captureBuilder.build(), new CameraCaptureSession.CaptureCallback() {
                            @Override
                            public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
                                super.onCaptureCompleted(session, request, result);
                                Log.d(TAG, "JPEG捕获请求执行完成，结果：" + result.get(CaptureResult.JPEG_QUALITY));
                            }
                        }, mBackgroundHandler);
                    } catch (CameraAccessException e) {
                        Log.e(TAG, "发送JPEG捕获请求失败", e);
                        isCaptureCompleted = true;
                        mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                    }
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                    Log.e(TAG, "JPEG捕获会话配置失败");
                    isCaptureCompleted = true;
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                }
            }, mBackgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "创建JPEG捕获会话失败", e);
            isCaptureCompleted = true;
            mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
        }
    }

    /**
     * 直接保存JPEG图像数据（无需格式转换）
     */
    private void saveJpegImage(Image image) {
        // JPEG格式只有一个平面，直接读取字节数据
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer buffer = planes[0].getBuffer();
        byte[] jpegData = new byte[buffer.remaining()];
        buffer.get(jpegData);

        // 创建带时间戳的文件名
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "SPECIAL_CAM_JPEG_" + CAMERA_ID + "_" + timeStamp + ".jpg";
        File storageDir = mContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);

        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        File jpgFile = new File(storageDir, fileName);

        // 写入文件
        try (FileOutputStream fos = new FileOutputStream(jpgFile)) {
            fos.write(jpegData);
            Log.d(TAG, "JPEG图片保存成功：" + jpgFile.getAbsolutePath());
            Toast.makeText(mContext, "JPEG拍照成功：" + fileName, Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e(TAG, "保存JPEG文件失败", e);
            Toast.makeText(mContext, "图片保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 启动后台线程
     */
    private void startBackgroundThread() {
        mBackgroundThread = new HandlerThread("SpecialCameraJpegThread");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
    }

    /**
     * 停止后台线程
     */
    private void stopBackgroundThread() {
        if (mBackgroundThread != null) {
            mBackgroundThread.quitSafely();
            try {
                mBackgroundThread.join();
                mBackgroundThread = null;
                mBackgroundHandler = null;
            } catch (InterruptedException e) {
                Log.e(TAG, "停止后台线程失败", e);
            }
        }
    }

    /**
     * 释放所有摄像头资源
     */
    public void closeCamera() {
        // 移除超时消息
        mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
        // 释放会话
        if (mCaptureSession != null) {
            mCaptureSession.close();
            mCaptureSession = null;
        }
        // 释放摄像头
        if (mCameraDevice != null) {
            mCameraDevice.close();
            mCameraDevice = null;
        }
        // 释放ImageReader
        if (mImageReader != null) {
            mImageReader.close();
            mImageReader = null;
        }
        // 停止后台线程
        stopBackgroundThread();
    }
}