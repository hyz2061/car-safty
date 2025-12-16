//package com.example.truehelloworld;
//
//import android.content.Context;
//import android.graphics.Bitmap;
//import android.graphics.ImageFormat;
//import android.graphics.YuvImage;
//import android.hardware.camera2.CameraAccessException;
//import android.hardware.camera2.CameraCaptureSession;
//import android.hardware.camera2.CameraCharacteristics;
//import android.hardware.camera2.CameraDevice;
//import android.hardware.camera2.CameraManager;
//import android.hardware.camera2.CaptureRequest;
//import android.hardware.camera2.CaptureResult;
//import android.hardware.camera2.TotalCaptureResult;
//import android.hardware.camera2.params.StreamConfigurationMap;
//import android.media.Image;
//import android.media.ImageReader;
//import android.os.Handler;
//import android.os.HandlerThread;
//import android.util.Log;
//import android.util.Size;
//import android.view.Surface;
//import android.widget.Toast;
//
//import androidx.annotation.NonNull;
//
//import java.io.ByteArrayOutputStream;
//import java.io.File;
//import java.io.FileOutputStream;
//import java.io.IOException;
//import java.nio.ByteBuffer;
//import java.text.SimpleDateFormat;
//import java.util.Arrays;
//import java.util.Collections;
//import java.util.Date;
//import java.util.Locale;
//
//public class SpecialCameraCapture {
//    private static final String TAG = "SpecialCameraCapture";
//    private static final String CAMERA_ID = "151"; // 你的特殊摄像头ID
//    private static final int IMAGE_WIDTH = 640;
//    private static final int IMAGE_HEIGHT = 480;
//
//    // 畸变校正参数（桶形畸变）
//    private static final float DISTORTION_FACTOR = 0.15f;
//    // 伪彩模式
//    public enum PseudoColorMode {
//        RAINBOW, HEAT_MAP, BLUE_RED, GRAY_REVERSE, ORIGINAL_RGB // 新增原始RGB模式
//    }
//    private PseudoColorMode colorMode = PseudoColorMode.RAINBOW;
//
//    private Context mContext;
//    private CameraManager mCameraManager;
//    private CameraDevice mCameraDevice;
//    private CameraCaptureSession mCaptureSession;
//    private ImageReader mImageReader;
//    private Handler mBackgroundHandler;
//    private HandlerThread mBackgroundThread;
//
//    public SpecialCameraCapture(Context context) {
//        mContext = context;
//        mCameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
//    }
//
//    public void setPseudoColorMode(PseudoColorMode mode) {
//        this.colorMode = mode;
//    }
//
//    /**
//     * 启动摄像头捕获
//     */
//    public void captureSpecialCamera() {
//        try {
//            String[] cameraIds = mCameraManager.getCameraIdList();
//            if (!Arrays.asList(cameraIds).contains(CAMERA_ID)) {
//                Toast.makeText(mContext, "未找到特殊摄像头：" + CAMERA_ID, Toast.LENGTH_SHORT).show();
//                return;
//            }
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "获取摄像头列表失败", e);
//            return;
//        }
//
//        startBackgroundThread();
//        initImageReader();
//        openCamera();
//    }
//
//    /**
//     * 初始化ImageReader（YUV_420_888格式）
//     */
//    private void initImageReader() {
//        try {
//            CameraCharacteristics characteristics = mCameraManager.getCameraCharacteristics(CAMERA_ID);
//            StreamConfigurationMap map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
//            if (map != null) {
//                for (int format : map.getOutputFormats()) {
//                    Size[] sizes = map.getOutputSizes(format);
//                    Log.d(TAG, "特殊摄像头支持格式：" + format + "，尺寸：" + Arrays.toString(sizes));
//                }
//            }
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "获取摄像头特性失败", e);
//        }
//
//        mImageReader = ImageReader.newInstance(IMAGE_WIDTH, IMAGE_HEIGHT, ImageFormat.YUV_420_888, 1);
//        mImageReader.setOnImageAvailableListener(reader -> {
//            try (Image image = reader.acquireNextImage()) {
//                if (image != null) {
//                    Log.d(TAG, "捕获到YUV_420_888数据，开始转换为RGB");
//                    // 1. YUV_420_888转NV21（YUV420SP）
//                    byte[] nv21 = yuv420888ToNv21(image);
//                    // 2. 模仿C++代码实现NV21转RGB
//                    int[] rgbArray = yuv420sp2rgb(nv21, IMAGE_WIDTH, IMAGE_HEIGHT);
//                    // 3. RGB数组转Bitmap
//                    Bitmap rgbBitmap = Bitmap.createBitmap(rgbArray, IMAGE_WIDTH, IMAGE_HEIGHT, Bitmap.Config.ARGB_8888);
//                    // 4. 畸变校正
//                    Bitmap correctedBitmap = correctDistortionWithoutOpenCV(rgbBitmap);
//                    // 5. 伪彩转换（或保留原始RGB）
//                    Bitmap finalBitmap = colorMode == PseudoColorMode.ORIGINAL_RGB ?
//                        correctedBitmap : grayToPseudoColor(getGrayBitmap(correctedBitmap));
//                    // 6. 保存图片
//                    saveBitmapToJpg(finalBitmap);
//                    // 释放资源
//                    rgbBitmap.recycle();
//                    correctedBitmap.recycle();
//                    finalBitmap.recycle();
//                    closeCamera();
//                }
//            }
//        }, mBackgroundHandler);
//    }
//
//    /**
//     * 核心：模仿C++代码实现YUV420SP（NV21）转RGB
//     * 完全还原C++的色彩公式、逐2行处理、饱和截断逻辑
//     */
//    private int[] yuv420sp2rgb(byte[] nv21, int w, int h) {
//        int[] rgb = new int[w * h]; // 每个元素存ARGB（A=255）
//        int ySize = w * h;
//        // C++中是unsigned char，Java中byte是有符号的，需&0xFF转无符号
//        byte[] yData = new byte[ySize];
//        byte[] uvData = new byte[ySize / 2];
//        System.arraycopy(nv21, 0, yData, 0, ySize);
//        System.arraycopy(nv21, ySize, uvData, 0, ySize / 2);
//
//        int yPtr = 0;    // Y分量指针
//        int uvPtr = 0;   // UV分量指针
//        int rgbPtr = 0;  // RGB数组指针
//
//        // 原C++代码：逐2行处理（每2行共享UV分量）
//        for (int y = 0; y < h; y += 2) {
//            int yRow0 = yPtr;          // 第y行Y起始位置
//            int yRow1 = yPtr + w;      // 第y+1行Y起始位置
//            int rgbRow0 = rgbPtr;      // 第y行RGB起始位置
//            int rgbRow1 = rgbPtr + w;  // 第y+1行RGB起始位置
//
//            // 原C++代码：批量处理8个像素（模仿NEON的8像素批量）
//            int batchCount = w / 8;
//            int remain = w - batchCount * 8;
//
//            // 1. 批量处理8个像素（还原C++的nn循环）
//            for (int b = 0; b < batchCount; b++) {
//                for (int p = 0; p < 8; p++) { // 每次处理8个像素
//                    int v = (uvData[uvPtr] & 0xFF) - 128;
//                    int u = (uvData[uvPtr + 1] & 0xFF) - 128;
//                    // 色彩转换公式（还原C++的定点运算）
//                    int ruv = 90 * v;
//                    int guv = -46 * v - 22 * u;
//                    int buv = 113 * u;
//
//                    // 处理第y行的第p个像素
//                    int y0 = (yData[yRow0 + p] & 0xFF) << 6;
//                    int r0 = saturateCastUchar((y0 + ruv) >> 6);
//                    int g0 = saturateCastUchar((y0 + guv) >> 6);
//                    int b0 = saturateCastUchar((y0 + buv) >> 6);
//                    rgb[rgbRow0 + p] = 0xFF000000 | (r0 << 16) | (g0 << 8) | b0; // ARGB
//
//                    // 处理第y+1行的第p个像素
//                    int y1 = (yData[yRow1 + p] & 0xFF) << 6;
//                    int r1 = saturateCastUchar((y1 + ruv) >> 6);
//                    int g1 = saturateCastUchar((y1 + guv) >> 6);
//                    int b1 = saturateCastUchar((y1 + buv) >> 6);
//                    rgb[rgbRow1 + p] = 0xFF000000 | (r1 << 16) | (g1 << 8) | b1; // ARGB
//                }
//                // 指针偏移：8个像素占1组UV（2字节），原C++中vuptr +=8是NEON批量处理的偏移
//                yRow0 += 8;
//                yRow1 += 8;
//                rgbRow0 += 8;
//                rgbRow1 += 8;
//                uvPtr += 2; // 每8个像素（2行×4列）共享4组UV？还原C++余数处理逻辑
//            }
//
//            // 2. 处理剩余像素（还原C++的remain循环，逐2个处理）
//            for (int p = 0; p < remain; p += 2) {
//                int v = (uvData[uvPtr] & 0xFF) - 128;
//                int u = (uvData[uvPtr + 1] & 0xFF) - 128;
//                int ruv = 90 * v;
//                int guv = -46 * v - 22 * u;
//                int buv = 113 * u;
//
//                // 处理第y行的第p个像素
//                int y00 = (yData[yRow0 + p] & 0xFF) << 6;
//                int r00 = saturateCastUchar((y00 + ruv) >> 6);
//                int g00 = saturateCastUchar((y00 + guv) >> 6);
//                int b00 = saturateCastUchar((y00 + buv) >> 6);
//                rgb[rgbRow0 + p] = 0xFF000000 | (r00 << 16) | (g00 << 8) | b00;
//
//                // 处理第y行的第p+1个像素
//                int y01 = (yData[yRow0 + p + 1] & 0xFF) << 6;
//                int r01 = saturateCastUchar((y01 + ruv) >> 6);
//                int g01 = saturateCastUchar((y01 + guv) >> 6);
//                int b01 = saturateCastUchar((y01 + buv) >> 6);
//                rgb[rgbRow0 + p + 1] = 0xFF000000 | (r01 << 16) | (g01 << 8) | b01;
//
//                // 处理第y+1行的第p个像素
//                int y10 = (yData[yRow1 + p] & 0xFF) << 6;
//                int r10 = saturateCastUchar((y10 + ruv) >> 6);
//                int g10 = saturateCastUchar((y10 + guv) >> 6);
//                int b10 = saturateCastUchar((y10 + buv) >> 6);
//                rgb[rgbRow1 + p] = 0xFF000000 | (r10 << 16) | (g10 << 8) | b10;
//
//                // 处理第y+1行的第p+1个像素
//                int y11 = (yData[yRow1 + p + 1] & 0xFF) << 6;
//                int r11 = saturateCastUchar((y11 + ruv) >> 6);
//                int g11 = saturateCastUchar((y11 + guv) >> 6);
//                int b11 = saturateCastUchar((y11 + buv) >> 6);
//                rgb[rgbRow1 + p + 1] = 0xFF000000 | (r11 << 16) | (g11 << 8) | b11;
//
//                yRow0 += 2;
//                yRow1 += 2;
//                rgbRow0 += 2;
//                rgbRow1 += 2;
//                uvPtr += 2;
//            }
//
//            // 行指针偏移：2行Y数据
//            yPtr += 2 * w;
//            rgbPtr += 2 * w;
//        }
//
//        return rgb;
//    }
//
//    /**
//     * 还原C++的SATURATE_CAST_UCHAR宏：饱和截断到0~255
//     */
//    private int saturateCastUchar(int val) {
//        return Math.max(0, Math.min(255, val));
//    }
//
//    /**
//     * YUV_420_888转NV21（YUV420SP）
//     */
//    private byte[] yuv420888ToNv21(Image image) {
//        Image.Plane[] planes = image.getPlanes();
//        ByteBuffer yBuffer = planes[0].getBuffer();
//        ByteBuffer uBuffer = planes[1].getBuffer();
//        ByteBuffer vBuffer = planes[2].getBuffer();
//
//        int ySize = yBuffer.remaining();
//        int uSize = uBuffer.remaining();
//        int vSize = vBuffer.remaining();
//
//        byte[] nv21 = new byte[ySize + uSize + vSize];
//        yBuffer.get(nv21, 0, ySize);
//
//        int uvIndex = ySize;
//        byte[] uBytes = new byte[uSize];
//        byte[] vBytes = new byte[vSize];
//        uBuffer.get(uBytes);
//        vBuffer.get(vBytes);
//
//        // NV21是V在前，U在后
//        for (int i = 0; i < uSize; i++) {
//            nv21[uvIndex++] = vBytes[i];
//            nv21[uvIndex++] = uBytes[i];
//        }
//
//        return nv21;
//    }
//
//    /**
//     * RGB Bitmap转灰度Bitmap（用于伪彩转换）
//     */
//    private Bitmap getGrayBitmap(Bitmap rgbBitmap) {
//        int w = rgbBitmap.getWidth();
//        int h = rgbBitmap.getHeight();
//        Bitmap grayBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
//        int[] pixels = new int[w * h];
//        rgbBitmap.getPixels(pixels, 0, w, 0, 0, w, h);
//        for (int i = 0; i < pixels.length; i++) {
//            int r = (pixels[i] >> 16) & 0xFF;
//            int g = (pixels[i] >> 8) & 0xFF;
//            int b = pixels[i] & 0xFF;
//            int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
//            pixels[i] = 0xFF000000 | (gray << 16) | (gray << 8) | gray;
//        }
//        grayBitmap.setPixels(pixels, 0, w, 0, 0, w, h);
//        return grayBitmap;
//    }
//
//    /**
//     * 纯Java畸变校正（桶形畸变）
//     */
//    private Bitmap correctDistortionWithoutOpenCV(Bitmap srcBitmap) {
//        int w = srcBitmap.getWidth();
//        int h = srcBitmap.getHeight();
//        Bitmap dstBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
//        float centerX = w / 2f;
//        float centerY = h / 2f;
//        float maxRadius = (float) Math.sqrt(centerX * centerX + centerY * centerY);
//
//        for (int y = 0; y < h; y++) {
//            for (int x = 0; x < w; x++) {
//                float dx = x - centerX;
//                float dy = y - centerY;
//                float radius = (float) Math.sqrt(dx * dx + dy * dy);
//                float correctedRadius = radius * (1 - DISTORTION_FACTOR * (radius / maxRadius) * (radius / maxRadius));
//                float scale = radius == 0 ? 1 : correctedRadius / radius;
//                int newX = Math.max(0, Math.min((int) (centerX + dx * scale), w - 1));
//                int newY = Math.max(0, Math.min((int) (centerY + dy * scale), h - 1));
//                dstBitmap.setPixel(x, y, srcBitmap.getPixel(newX, newY));
//            }
//        }
//        return dstBitmap;
//    }
//
//    /**
//     * 伪彩转换（多模式）
//     */
//    private Bitmap grayToPseudoColor(Bitmap grayBitmap) {
//        int w = grayBitmap.getWidth();
//        int h = grayBitmap.getHeight();
//        Bitmap colorBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
//        int[] rowPixels = new int[w];
//
//        for (int y = 0; y < h; y++) {
//            grayBitmap.getPixels(rowPixels, 0, w, 0, y, w, 1);
//            for (int x = 0; x < w; x++) {
//                int gray = (rowPixels[x] >> 16) & 0xFF;
//                int r = 0, g = 0, b = 0;
//
//                switch (colorMode) {
//                    case RAINBOW:
//                        if (gray < 51) {b = 255; g = gray * 5;}
//                        else if (gray < 102) {b = 255 - (gray - 51) * 5; g = 255;}
//                        else if (gray < 153) {g = 255; r = (gray - 102) * 5;}
//                        else if (gray < 204) {g = 255 - (gray - 153) * 5; r = 255;}
//                        else {r = 255;}
//                        break;
//                    case HEAT_MAP:
//                        if (gray < 85) {r = gray * 3;}
//                        else if (gray < 170) {r = 255; g = (gray - 85) * 3;}
//                        else {r = 255; g = 255; b = (gray - 170) * 3;}
//                        break;
//                    case BLUE_RED:
//                        r = gray; b = 255 - gray;
//                        break;
//                    case GRAY_REVERSE:
//                        r = g = b = 255 - gray;
//                        break;
//                }
//                colorBitmap.setPixel(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
//            }
//        }
//        return colorBitmap;
//    }
//
//    /**
//     * 保存Bitmap为JPG文件
//     */
//    private void saveBitmapToJpg(Bitmap bitmap) {
//        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
//        String fileName = "SPECIAL_CAM_RGB_" + CAMERA_ID + "_" + timeStamp + ".jpg";
//        File storageDir = mContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
//
//        if (storageDir != null && !storageDir.exists()) {
//            storageDir.mkdirs();
//        }
//        File jpgFile = new File(storageDir, fileName);
//
//        try (FileOutputStream fos = new FileOutputStream(jpgFile);
//             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
//            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
//            baos.writeTo(fos);
//            Log.d(TAG, "RGB图片保存成功：" + jpgFile.getAbsolutePath());
//            Toast.makeText(mContext, "图片保存成功：" + fileName, Toast.LENGTH_LONG).show();
//        } catch (IOException e) {
//            Log.e(TAG, "保存JPG文件失败", e);
//            Toast.makeText(mContext, "图片保存失败", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    /**
//     * 打开摄像头
//     */
//    private void openCamera() {
//        try {
//            mCameraManager.openCamera(CAMERA_ID, new CameraDevice.StateCallback() {
//                @Override
//                public void onOpened(@NonNull CameraDevice camera) {
//                    mCameraDevice = camera;
//                    Log.d(TAG, "特殊摄像头 " + CAMERA_ID + " 打开成功");
//                    createCaptureSession();
//                }
//
//                @Override
//                public void onDisconnected(@NonNull CameraDevice camera) {
//                    camera.close();
//                    mCameraDevice = null;
//                }
//
//                @Override
//                public void onError(@NonNull CameraDevice camera, int error) {
//                    camera.close();
//                    mCameraDevice = null;
//                    Log.e(TAG, "摄像头打开失败，错误码：" + error);
//                    Toast.makeText(mContext, "摄像头打开失败：" + error, Toast.LENGTH_SHORT).show();
//                }
//            }, mBackgroundHandler);
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "打开摄像头异常", e);
//        }
//    }
//
//    /**
//     * 创建捕获会话
//     */
//    private void createCaptureSession() {
//        try {
//            Surface surface = mImageReader.getSurface();
//            CaptureRequest.Builder captureBuilder = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
//            captureBuilder.addTarget(surface);
////            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
////            captureBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
//
//            mCameraDevice.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
//                @Override
//                public void onConfigured(@NonNull CameraCaptureSession session) {
//                    mCaptureSession = session;
//                    try {
//                        session.capture(captureBuilder.build(), new CameraCaptureSession.CaptureCallback() {
//                            @Override
//                            public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
//                                super.onCaptureCompleted(session, request, result);
//                                Log.d(TAG, "捕获请求执行完成");
//                            }
//                        }, mBackgroundHandler);
//                    } catch (CameraAccessException e) {
//                        Log.e(TAG, "发送捕获请求失败", e);
//                    }
//                }
//
//                @Override
//                public void onConfigureFailed(@NonNull CameraCaptureSession session) {
//                    Log.e(TAG, "捕获会话配置失败");
//                }
//            }, mBackgroundHandler);
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "创建捕获会话失败", e);
//        }
//    }
//
//    /**
//     * 启动后台线程
//     */
//    private void startBackgroundThread() {
//        mBackgroundThread = new HandlerThread("SpecialCameraThread");
//        mBackgroundThread.start();
//        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
//    }
//
//    /**
//     * 停止后台线程
//     */
//    private void stopBackgroundThread() {
//        mBackgroundThread.quitSafely();
//        try {
//            mBackgroundThread.join();
//            mBackgroundThread = null;
//            mBackgroundHandler = null;
//        } catch (InterruptedException e) {
//            Log.e(TAG, "停止后台线程失败", e);
//        }
//    }
//
//    /**
//     * 关闭摄像头
//     */
//    public void closeCamera() {
//        if (mCaptureSession != null) {
//            mCaptureSession.close();
//            mCaptureSession = null;
//        }
//        if (mCameraDevice != null) {
//            mCameraDevice.close();
//            mCameraDevice = null;
//        }
//        if (mImageReader != null) {
//            mImageReader.close();
//            mImageReader = null;
//        }
//        stopBackgroundThread();
//    }
//}





package com.example.truehelloworld;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import android.os.Handler;
import android.os.HandlerThread;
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

public class SpecialCameraCapture {
    private static final String TAG = "SpecialCameraCapture";
    private static final String CAMERA_ID = "151"; // 你的特殊摄像头ID
    private static final int IMAGE_WIDTH = 640;
    private static final int IMAGE_HEIGHT = 480;

    // 畸变校正参数（桶形畸变）
    private static final float DISTORTION_FACTOR = 0.15f;
    // 伪彩模式
    public enum PseudoColorMode {
        RAINBOW, HEAT_MAP, BLUE_RED, GRAY_REVERSE, ORIGINAL_RGB // 原始RGB模式
    }
    private PseudoColorMode colorMode = PseudoColorMode.RAINBOW;

    // 输出模式
    public enum OutputMode {
        SAVE_TO_FILE,    // 保存到本地文件
        SEND_TO_SERVER,  // 发送到服务器
        BOTH             // 两者都做
    }
    private OutputMode outputMode = OutputMode.SAVE_TO_FILE;

    // 是否开启连续流模式
    private boolean streamingMode = false;

    private Context mContext;
    private CameraManager mCameraManager;
    private CameraDevice mCameraDevice;
    private CameraCaptureSession mCaptureSession;
    private ImageReader mImageReader;
    private Handler mBackgroundHandler;
    private HandlerThread mBackgroundThread;

    public SpecialCameraCapture(Context context) {
        mContext = context;
        mCameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
    }

    public void setPseudoColorMode(PseudoColorMode mode) {
        this.colorMode = mode;
    }

    /**
     * 设置输出模式
     */
    public void setOutputMode(OutputMode mode) {
        this.outputMode = mode;
    }

    /**
     * 开启/关闭连续流模式
     * 连续流模式会持续发送帧到服务器，而不是单次拍照
     */
    public void setStreamingMode(boolean streaming) {
        this.streamingMode = streaming;
    }

    /**
     * 启动摄像头捕获
     */
    public void captureSpecialCamera() {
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

        startBackgroundThread();
        initImageReader();
        openCamera();
    }

    /**
     * 初始化ImageReader（YUV_420_888格式）
     */
    private void initImageReader() {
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

        mImageReader = ImageReader.newInstance(IMAGE_WIDTH, IMAGE_HEIGHT, ImageFormat.YUV_420_888, 1);
        mImageReader.setOnImageAvailableListener(reader -> {
            try (Image image = reader.acquireNextImage()) {
                if (image != null) {
                    Log.d(TAG, "捕获到YUV_420_888数据，开始转换为Bitmap");
                    // 1. YUV_420_888转NV21
                    byte[] nv21 = yuv420888ToNv21(image);
                    // 2. 调用系统YuvImage实现NV21转Bitmap（核心：替换为系统API）
                    Bitmap nv21Bitmap = nv21ToBitmap(nv21, IMAGE_WIDTH, IMAGE_HEIGHT);
                    if (nv21Bitmap == null) {
                        Toast.makeText(mContext, "NV21转Bitmap失败", Toast.LENGTH_SHORT).show();
                        closeCamera();
                        return;
                    }
                    // 3. 畸变校正
                    Bitmap correctedBitmap = correctDistortionWithoutOpenCV(nv21Bitmap);
                    // 4. 根据模式处理伪彩或保留原始RGB
                    Bitmap finalBitmap;
                    if (colorMode == PseudoColorMode.ORIGINAL_RGB) {
                        finalBitmap = correctedBitmap;
                    } else {
                        // 转灰度后做伪彩
                        Bitmap grayBitmap = getGrayBitmap(correctedBitmap);
                        finalBitmap = grayToPseudoColor(grayBitmap);
                        grayBitmap.recycle(); // 释放灰度Bitmap
                    }
                    // 5. 保存图片或发送到服务器
                    handleOutput(finalBitmap);
                    // 释放资源
                    nv21Bitmap.recycle();
                    correctedBitmap.recycle();
                    // 如果不是流模式，关闭摄像头
                    if (!streamingMode) {
                        finalBitmap.recycle();
                        closeCamera();
                    }
                }
            }
        }, mBackgroundHandler);
    }

    /**
     * 处理输出（保存到文件或发送到服务器）
     */
    private void handleOutput(Bitmap bitmap) {
        switch (outputMode) {
            case SAVE_TO_FILE:
                saveBitmapToJpg(bitmap);
                break;
            case SEND_TO_SERVER:
                sendToServer(bitmap);
                break;
            case BOTH:
                saveBitmapToJpg(bitmap);
                sendToServer(bitmap);
                break;
        }
    }

    /**
     * 发送 Bitmap 到服务器
     */
    private void sendToServer(Bitmap bitmap) {
        SocketManager socketManager = SocketManager.getInstance();
        if (socketManager.isConnected()) {
            socketManager.sendFrame(bitmap, "special");
            Log.d(TAG, "已发送特殊摄像头帧到服务器");
        } else {
            Log.w(TAG, "未连接到服务器，无法发送帧");
            // 在主线程显示 Toast
            new Handler(mContext.getMainLooper()).post(() ->
                Toast.makeText(mContext, "未连接到服务器", Toast.LENGTH_SHORT).show()
            );
        }
    }

    /**
     * 【核心】将Kotlin的nv21ToBitmap转为Java，使用Android原生YuvImage类
     * @param nv21 NV21格式的YUV数据
     * @param width 图像宽度
     * @param height 图像高度
     * @return 转换后的Bitmap，失败返回null
     */
    private Bitmap nv21ToBitmap(byte[] nv21, int width, int height) {
        try {
            // 1. 创建Android原生YuvImage对象，指定格式为NV21
            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, width, height, null);
            // 2. 将YUV数据压缩为JPEG字节流
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            // 压缩质量100（无损），压缩区域为整幅图像
            yuvImage.compressToJpeg(new Rect(0, 0, width, height), 100, out);
            // 3. 将JPEG字节流解码为Bitmap
            byte[] imageBytes = out.toByteArray();
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            // 4. 释放流资源
            out.close();
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "NV21转Bitmap失败", e);
            return null;
        }
    }

    /**
     * YUV_420_888转NV21（原有逻辑，保留）
     */
    private byte[] yuv420888ToNv21(Image image) {
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];
        // 复制Y分量
        yBuffer.get(nv21, 0, ySize);

        // 复制UV分量（NV21是V在前，U在后交叉存储）
        int uvIndex = ySize;
        byte[] uBytes = new byte[uSize];
        byte[] vBytes = new byte[vSize];
        uBuffer.get(uBytes);
        vBuffer.get(vBytes);

        for (int i = 0; i < uSize; i++) {
            nv21[uvIndex++] = vBytes[i];
            nv21[uvIndex++] = uBytes[i];
        }

        return nv21;
    }

    /**
     * 纯Java实现桶形畸变校正（原有逻辑，保留）
     */
    private Bitmap correctDistortionWithoutOpenCV(Bitmap srcBitmap) {
        int width = srcBitmap.getWidth();
        int height = srcBitmap.getHeight();
        Bitmap dstBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        // 图像中心坐标
        float centerX = width / 2f;
        float centerY = height / 2f;
        // 图像最大半径（从中心到角落）
        float maxRadius = (float) Math.sqrt(centerX * centerX + centerY * centerY);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // 计算当前像素相对于中心的坐标
                float dx = x - centerX;
                float dy = y - centerY;
                // 计算当前像素到中心的距离
                float radius = (float) Math.sqrt(dx * dx + dy * dy);
                // 桶形畸变校正核心公式
                float correctedRadius = radius * (1 - DISTORTION_FACTOR * (radius / maxRadius) * (radius / maxRadius));

                // 计算校正后的像素坐标
                float scale = radius == 0 ? 1 : correctedRadius / radius;
                int newX = (int) (centerX + dx * scale);
                int newY = (int) (centerY + dy * scale);

                // 边界检查：超出范围则取边缘像素
                newX = Math.max(0, Math.min(newX, width - 1));
                newY = Math.max(0, Math.min(newY, height - 1));

                // 最近邻插值赋值
                int pixel = srcBitmap.getPixel(newX, newY);
                dstBitmap.setPixel(x, y, pixel);
            }
        }
        return dstBitmap;
    }

    /**
     * RGB Bitmap转灰度Bitmap（原有逻辑，保留）
     */
    private Bitmap getGrayBitmap(Bitmap rgbBitmap) {
        int width = rgbBitmap.getWidth();
        int height = rgbBitmap.getHeight();
        Bitmap grayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] pixels = new int[width * height];
        // 读取RGB像素数组
        rgbBitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        // 转灰度公式：Y = 0.299R + 0.587G + 0.114B
        for (int i = 0; i < pixels.length; i++) {
            int r = (pixels[i] >> 16) & 0xFF;
            int g = (pixels[i] >> 8) & 0xFF;
            int b = pixels[i] & 0xFF;
            int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
            // 灰度图的RGB分量相同
            pixels[i] = 0xFF000000 | (gray << 16) | (gray << 8) | gray;
        }
        // 写入灰度像素
        grayBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return grayBitmap;
    }

    /**
     * 多模式伪彩转换（原有逻辑，保留）
     */
    private Bitmap grayToPseudoColor(Bitmap grayBitmap) {
        int width = grayBitmap.getWidth();
        int height = grayBitmap.getHeight();
        Bitmap colorBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] rowPixels = new int[width]; // 行缓存优化

        for (int y = 0; y < height; y++) {
            grayBitmap.getPixels(rowPixels, 0, width, 0, y, width, 1);
            for (int x = 0; x < width; x++) {
                // 获取灰度值（0-255）
                int gray = (rowPixels[x] >> 16) & 0xFF;
                int r = 0, g = 0, b = 0;

                // 根据选择的模式生成伪彩
                switch (colorMode) {
                    case RAINBOW: // 彩虹色谱
                        if (gray < 51) {
                            b = 255; g = gray * 5; r = 0;
                        } else if (gray < 102) {
                            b = 255 - (gray - 51) * 5; g = 255; r = 0;
                        } else if (gray < 153) {
                            b = 0; g = 255; r = (gray - 102) * 5;
                        } else if (gray < 204) {
                            b = 0; g = 255 - (gray - 153) * 5; r = 255;
                        } else {
                            b = 0; g = 0; r = 255;
                        }
                        break;
                    case HEAT_MAP: // 热成像铁红
                        if (gray < 85) {
                            r = gray * 3; g = 0; b = 0;
                        } else if (gray < 170) {
                            r = 255; g = (gray - 85) * 3; b = 0;
                        } else {
                            r = 255; g = 255; b = (gray - 170) * 3;
                        }
                        break;
                    case BLUE_RED: // 蓝红渐变
                        r = gray;
                        b = 255 - gray;
                        g = 0;
                        break;
                    case GRAY_REVERSE: // 灰度反转
                        r = g = b = 255 - gray;
                        break;
                }
                // 设置伪彩像素（ARGB格式）
                colorBitmap.setPixel(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
        return colorBitmap;
    }

    /**
     * 保存Bitmap为JPG文件（原有逻辑，保留）
     */
    private void saveBitmapToJpg(Bitmap bitmap) {
        // 创建带时间戳的文件名
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "SPECIAL_CAM_" + CAMERA_ID + "_" + timeStamp + ".jpg";
        File storageDir = mContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);

        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        File jpgFile = new File(storageDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(jpgFile);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            // 压缩Bitmap为JPEG，质量80
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            // 写入文件
            baos.writeTo(fos);
            Log.d(TAG, "图片保存成功：" + jpgFile.getAbsolutePath());
            Toast.makeText(mContext, "图片保存成功：" + fileName, Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e(TAG, "保存JPG文件失败", e);
            Toast.makeText(mContext, "图片保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 打开特殊摄像头（原有逻辑，保留）
     */
    private void openCamera() {
        try {
            mCameraManager.openCamera(CAMERA_ID, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(@NonNull CameraDevice camera) {
                    mCameraDevice = camera;
                    Log.d(TAG, "特殊摄像头 " + CAMERA_ID + " 打开成功");
                    createCaptureSession();
                }

                @Override
                public void onDisconnected(@NonNull CameraDevice camera) {
                    camera.close();
                    mCameraDevice = null;
                }

                @Override
                public void onError(@NonNull CameraDevice camera, int error) {
                    camera.close();
                    mCameraDevice = null;
                    Log.e(TAG, "特殊摄像头打开失败，错误码：" + error);
                    Toast.makeText(mContext, "摄像头打开失败：" + error, Toast.LENGTH_SHORT).show();
                }
            }, mBackgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "打开特殊摄像头异常", e);
        }
    }

    /**
     * 创建捕获会话（原有逻辑，保留）
     */
    private void createCaptureSession() {
        try {
            Surface surface = mImageReader.getSurface();
            // 配置捕获请求（TEMPLATE_PREVIEW适配原始格式）
            CaptureRequest.Builder captureBuilder = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureBuilder.addTarget(surface);

            // 关闭自动对焦，减少硬件压力
            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
            captureBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);

            // 创建捕获会话
            mCameraDevice.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    mCaptureSession = session;
                    try {
                        // 发送单次捕获请求
                        session.capture(captureBuilder.build(), new CameraCaptureSession.CaptureCallback() {
                            @Override
                            public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
                                super.onCaptureCompleted(session, request, result);
                                Log.d(TAG, "特殊摄像头捕获请求执行完成");
                            }
                        }, mBackgroundHandler);
                    } catch (CameraAccessException e) {
                        Log.e(TAG, "发送捕获请求失败", e);
                    }
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                    Log.e(TAG, "捕获会话配置失败");
                }
            }, mBackgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "创建捕获会话失败", e);
        }
    }

    /**
     * 启动后台线程（原有逻辑，保留）
     */
    private void startBackgroundThread() {
        mBackgroundThread = new HandlerThread("SpecialCameraThread");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
    }

    /**
     * 停止后台线程（原有逻辑，保留）
     */
    private void stopBackgroundThread() {
        mBackgroundThread.quitSafely();
        try {
            mBackgroundThread.join();
            mBackgroundThread = null;
            mBackgroundHandler = null;
        } catch (InterruptedException e) {
            Log.e(TAG, "停止后台线程失败", e);
        }
    }

    /**
     * 开启连续流模式拍照（用于实时监控）
     */
    public void startStreaming() {
        outputMode = OutputMode.SEND_TO_SERVER;
        streamingMode = true;
        captureSpecialCamera();
    }

    /**
     * 停止连续流模式
     */
    public void stopStreaming() {
        streamingMode = false;
        closeCamera();
    }

    /**
     * 关闭摄像头并释放资源（原有逻辑，保留）
     */
    public void closeCamera() {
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