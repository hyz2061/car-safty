package com.example.truehelloworld;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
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

import java.io.ByteArrayOutputStream;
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
 * 修复流配置失败：使用TEMPLATE_PREVIEW模板实现YUY2格式拍照
 */
public class SpecialCameraYUY2Capture {
    private static final String TAG = "SpecialCameraYUY2";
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
    private Handler mTimeoutHandler;
    private boolean isCaptureCompleted = false;
    private boolean isSessionConfigured = false; // 标记会话是否配置完成

    public SpecialCameraYUY2Capture(Context context) {
        mContext = context;
        mCameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        // 初始化超时Handler
        mTimeoutHandler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                if (msg.what == MSG_CAPTURE_TIMEOUT && !isCaptureCompleted) {
                    Log.e(TAG, "YUY2捕获超时，强制释放资源");
                    Toast.makeText(mContext, "拍照超时", Toast.LENGTH_SHORT).show();
                    closeCamera();
                }
            }
        };
    }

    /**
     * 启动YUY2格式拍照（核心入口）
     */
    public void captureYUY2() {
        isCaptureCompleted = false;
        isSessionConfigured = false;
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
        // 3. 初始化ImageReader为YUY2格式（34）
        initYUY2ImageReader();
        // 4. 打开摄像头
        openCamera();
        // 5. 发送超时消息
        mTimeoutHandler.sendEmptyMessageDelayed(MSG_CAPTURE_TIMEOUT, CAPTURE_TIMEOUT);
    }

    /**
     * 初始化YUY2格式的ImageReader：降低缓冲区数量为1（减少流配置压力）
     */
    private void initYUY2ImageReader() {
        try {
            CameraCharacteristics characteristics = mCameraManager.getCameraCharacteristics(CAMERA_ID);
            StreamConfigurationMap map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map != null) {
                // 打印摄像头实际支持的YUY2分辨率（确认640x480是否真的支持）
                Size[] yuy2Sizes = map.getOutputSizes(ImageFormat.YUY2);
                Log.d(TAG, "摄像头实际支持的YUY2分辨率：" + Arrays.toString(yuy2Sizes));
                for (int format : map.getOutputFormats()) {
                    Size[] sizes = map.getOutputSizes(format);
                    Log.d(TAG, "特殊摄像头支持格式：" + format + "，尺寸：" + Arrays.toString(sizes));
                }
            }
        } catch (CameraAccessException e) {
            Log.e(TAG, "获取摄像头特性失败", e);
        }

        // 关键修改1：缓冲区数量改为1（减少流配置压力，部分摄像头仅支持1缓冲区）
        mImageReader = ImageReader.newInstance(IMAGE_WIDTH, IMAGE_HEIGHT, ImageFormat.YUY2, 1);
        mImageReader.setOnImageAvailableListener(reader -> {
            // 关键：仅捕获一帧数据，立即关闭监听（避免预览模板连续输出）
            if (isCaptureCompleted) return;

            try (Image image = reader.acquireNextImage()) {
                if (image != null && !isCaptureCompleted) {
                    isCaptureCompleted = true;
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                    Log.d(TAG, "捕获到YUY2格式数据，开始转换为JPG");
                    convertYUY2ToJpgAndSave(image);
                    // 捕获后立即停止预览会话
                    stopPreviewSession();
                }
            }
        }, mBackgroundHandler);
    }

    /**
     * YUY2转NV21再编码为JPG（核心转换逻辑不变）
     */
    private void convertYUY2ToJpgAndSave(Image yuy2Image) {
        Image.Plane[] planes = yuy2Image.getPlanes();
        ByteBuffer yuy2Buffer = planes[0].getBuffer();
        byte[] yuy2Data = new byte[yuy2Buffer.remaining()];
        yuy2Buffer.get(yuy2Data);

        // YUY2转NV21
        byte[] nv21Data = yuy2ToNv21(yuy2Data, IMAGE_WIDTH, IMAGE_HEIGHT);
        if (nv21Data == null) {
            Log.e(TAG, "YUY2转NV21失败");
            Toast.makeText(mContext, "数据转换失败", Toast.LENGTH_SHORT).show();
            closeCamera();
            return;
        }

        // NV21编码为JPG
        YuvImage yuvImage = new YuvImage(
                nv21Data,
                ImageFormat.NV21,
                IMAGE_WIDTH,
                IMAGE_HEIGHT,
                null
        );
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT), 80, outputStream);
        byte[] jpgData = outputStream.toByteArray();

        // 保存JPG
        saveJpgFile(jpgData);

        try {
            outputStream.close();
        } catch (IOException e) {
            Log.e(TAG, "关闭输出流失败", e);
        }
    }

    /**
     * YUY2转NV21的核心算法（不变）
     */
    private byte[] yuy2ToNv21(byte[] yuy2Data, int width, int height) {
        if (yuy2Data == null || yuy2Data.length == 0) {
            return null;
        }

        int ySize = width * height;
        int uvSize = ySize / 2;
        byte[] nv21 = new byte[ySize + uvSize];

        // 提取Y分量
        int yIndex = 0;
        for (int i = 0; i < yuy2Data.length; i += 4) {
            nv21[yIndex++] = yuy2Data[i];
            nv21[yIndex++] = yuy2Data[i + 2];
        }

        // 提取UV分量并重组
        int uvIndex = ySize;
        for (int i = 0; i < yuy2Data.length; i += 4) {
            byte u = yuy2Data[i + 1];
            byte v = yuy2Data[i + 3];
            nv21[uvIndex++] = v;
            nv21[uvIndex++] = u;
        }

        return nv21;
    }

    /**
     * 保存JPG文件（不变）
     */
    private void saveJpgFile(byte[] jpgData) {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "SPECIAL_CAM_YUY2_" + CAMERA_ID + "_" + timeStamp + ".jpg";
        File storageDir = mContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);

        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        File jpgFile = new File(storageDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(jpgFile)) {
            fos.write(jpgData);
            Log.d(TAG, "JPG图片保存成功：" + jpgFile.getAbsolutePath());
            Toast.makeText(mContext, "YUY2拍照成功：" + fileName, Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e(TAG, "保存JPG文件失败", e);
            Toast.makeText(mContext, "图片保存失败", Toast.LENGTH_SHORT).show();
        } finally {
            // 保存完成后释放所有资源
            closeCamera();
        }
    }

    /**
     * 打开摄像头（不变）
     */
    private void openCamera() {
        try {
            mCameraManager.openCamera(CAMERA_ID, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(@NonNull CameraDevice camera) {
                    mCameraDevice = camera;
                    Log.d(TAG, "特殊摄像头 " + CAMERA_ID + " 打开成功");
                    createYUY2CaptureSession();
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
     * 创建捕获会话：核心修改2 - 使用TEMPLATE_PREVIEW模板
     */
    private void createYUY2CaptureSession() {
        try {
            Surface yuy2Surface = mImageReader.getSurface();
            // 关键修改2：替换为TEMPLATE_PREVIEW模板（原始格式兼容性最好）
            CaptureRequest.Builder captureBuilder = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureBuilder.addTarget(yuy2Surface);

            // 简化参数，减少硬件压力
            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
            captureBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
            captureBuilder.set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF);

            // 创建捕获会话
            mCameraDevice.createCaptureSession(Collections.singletonList(yuy2Surface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    mCaptureSession = session;
                    isSessionConfigured = true;
                    Log.d(TAG, "YUY2捕获会话配置成功");
                    try {
                        // 关键：预览模板需发送重复请求（setRepeatingRequest），捕获一帧后会被停止
                        session.setRepeatingRequest(captureBuilder.build(), new CameraCaptureSession.CaptureCallback() {
                            @Override
                            public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
                                super.onCaptureCompleted(session, request, result);
                                Log.d(TAG, "YUY2预览帧捕获完成");
                            }
                        }, mBackgroundHandler);
                    } catch (CameraAccessException e) {
                        Log.e(TAG, "发送YUY2预览请求失败", e);
                        isCaptureCompleted = true;
                        mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                    }
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                    Log.e(TAG, "YUY2捕获会话配置失败");
                    isCaptureCompleted = true;
                    mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
                    Toast.makeText(mContext, "流配置失败：摄像头不支持YUY2格式的预览流", Toast.LENGTH_SHORT).show();
                    closeCamera();
                }
            }, mBackgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "创建YUY2捕获会话失败", e);
            isCaptureCompleted = true;
            mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
        }
    }

    /**
     * 停止预览会话（捕获一帧后立即停止）
     */
    private void stopPreviewSession() {
        if (mCaptureSession != null && isSessionConfigured) {
            try {
                mCaptureSession.stopRepeating(); // 停止连续预览
                mCaptureSession.abortCaptures(); // 终止所有捕获请求
                Log.d(TAG, "YUY2预览会话已停止");
            } catch (CameraAccessException e) {
                Log.e(TAG, "停止预览会话失败", e);
            }
        }
    }

    /**
     * 启动后台线程（不变）
     */
    private void startBackgroundThread() {
        mBackgroundThread = new HandlerThread("SpecialCameraYUY2Thread");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
    }

    /**
     * 停止后台线程（不变）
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
     * 释放所有资源（不变）
     */
    public void closeCamera() {
        mTimeoutHandler.removeMessages(MSG_CAPTURE_TIMEOUT);
        stopPreviewSession(); // 先停止预览
        if (mCaptureSession != null) {
            mCaptureSession.close();
            mCaptureSession = null;
        }
        if (mCameraDevice != null) {
            mCameraDevice.close();
            mCameraDevice = null;
        }
        if (mImageReader != null) {
            mImageReader.close();
            mImageReader = null;
        }
        stopBackgroundThread();
    }
}