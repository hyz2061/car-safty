//package com.example.truehelloworld;
//import android.content.Context;
//import android.graphics.ImageFormat;
//import android.hardware.camera2.CameraAccessException;
//import android.hardware.camera2.CameraCharacteristics;
//import android.hardware.camera2.CameraManager;
//import android.hardware.camera2.params.StreamConfigurationMap;
//import android.os.Handler;
//import android.os.Looper;
//import android.util.Log;
//import android.util.Size;
//import android.widget.Toast;
//import androidx.annotation.NonNull;
//import androidx.annotation.OptIn;
//import androidx.camera.camera2.interop.Camera2CameraInfo;
//import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
//import androidx.camera.core.CameraInfo;
//import androidx.camera.core.CameraInfoUnavailableException;
//import androidx.camera.core.CameraSelector;
//import androidx.camera.core.ImageCapture;
//import androidx.camera.core.ImageCaptureException;
//import androidx.camera.core.resolutionselector.ResolutionSelector;
//import androidx.camera.core.resolutionselector.ResolutionStrategy;
//import androidx.camera.lifecycle.ProcessCameraProvider;
//import androidx.core.content.ContextCompat;
//import com.google.common.util.concurrent.ListenableFuture;
//import java.io.File;
//import java.text.SimpleDateFormat;
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.List;
//import java.util.Locale;
//import java.util.concurrent.ExecutionException;
//import java.util.concurrent.ExecutorService;
//import java.util.concurrent.Executors;
//
//public class MultiCameraCapture {
//    private static final String TAG = "MultiCameraCapture";
//    private final ExecutorService cameraExecutor;
//    private ProcessCameraProvider cameraProvider;
//    private final Context context;
//    private int currentCameraIndex = 0;
//    private String[] cameraIds;
//
//    public MultiCameraCapture(Context context) {
//        this.context = context;
//        this.cameraExecutor = Executors.newSingleThreadExecutor();
//    }
//
//    public void captureFromAllCameras() {
//        try {
//            // 获取 CameraManager
//            CameraManager cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
//            cameraIds = cameraManager.getCameraIdList();
//            if (cameraIds.length == 0) {
//                Toast.makeText(context, "未找到摄像头", Toast.LENGTH_SHORT).show();
//                return;
//            }
//
//            Log.d(TAG, "找到 " + cameraIds.length + " 个摄像头");
//
//            // 初始化 CameraX
//            ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
//            future.addListener(() -> {
//                try {
//                    cameraProvider = future.get();
//                    startSequentialCapture();
//                } catch (ExecutionException | InterruptedException e) {
//                    Log.e(TAG, "初始化 CameraX 失败", e);
//                    Toast.makeText(context, "相机初始化失败", Toast.LENGTH_SHORT).show();
//                } catch (CameraInfoUnavailableException e) {
//                    throw new RuntimeException(e);
//                }
//            }, ContextCompat.getMainExecutor(context));
//
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "访问摄像头失败", e);
//            Toast.makeText(context, "无法访问摄像头", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    private void startSequentialCapture() throws CameraInfoUnavailableException {
//        if (currentCameraIndex >= cameraIds.length) {
//            Toast.makeText(context, "所有摄像头拍摄完成", Toast.LENGTH_SHORT).show();
//            return;
//        }
//
//        String currentCameraId = cameraIds[currentCameraIndex];
//        Log.d(TAG, "开始拍摄摄像头: " + currentCameraId);
//
//        canCameraCaptureJpeg(currentCameraId);
//
//        // 添加延迟：如果是第一个摄像头，立即开始；否则等待1秒
////        if (currentCameraIndex > 0) {
//            new Handler(Looper.getMainLooper()).postDelayed(() -> {
//                try {
//                    actuallyCaptureForCamera(currentCameraId);
//                } catch (CameraInfoUnavailableException e) {
//                    throw new RuntimeException(e);
//                }
//            }, 2000); // 等待1秒
////        } else {
////            actuallyCaptureForCamera(currentCameraId);
////        }
//    }
//
//    // 将原来的拍摄逻辑提取到这个新方法中
//    private void actuallyCaptureForCamera(String cameraId) throws CameraInfoUnavailableException {
//        CameraSelector cameraSelector = createCameraSelectorForId(cameraId);
//
//        if (cameraSelector == null) {
//            Log.w(TAG, "无法为摄像头 " + cameraId + " 创建选择器，跳过");
//            currentCameraIndex++;
//            startSequentialCapture();
//            return;
//        }
//
//        // 检查选择器是否真的可用
//        if (!cameraProvider.hasCamera(cameraSelector)) {
//            Log.w(TAG, "摄像头选择器不可用，跳过摄像头: " + cameraId);
//            currentCameraIndex++;
//            startSequentialCapture();
//            return;
//        }
//
//
//        // 首先，创建一个 ResolutionSelector
//        ResolutionSelector resolutionSelector = new ResolutionSelector.Builder()
//            // 设置分辨率策略：首选640x480，如果设备不支持则选择最接近的更高分辨率
//            .setResolutionStrategy(
//                new ResolutionStrategy(
//                    new Size(640, 480),
//                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER
//                )
//            )
//            // 设置宽高比策略 (可选)
//            // .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
//            .build();
//
//
//        // 原有的拍摄逻辑...
//        ImageCapture imageCapture = new ImageCapture.Builder()
//                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
//                .setResolutionSelector(resolutionSelector)
//                .build();
////                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
//        try {
//            // 先解绑所有用例
//            cameraProvider.unbindAll();
//
//            // 绑定当前摄像头
//            cameraProvider.bindToLifecycle((androidx.lifecycle.LifecycleOwner) context,
//                    cameraSelector, imageCapture);
//
//            // 创建输出文件
//            File photoFile = createImageFile(cameraId);
//
//            // 配置输出选项
//            ImageCapture.OutputFileOptions outputFileOptions =
//                    new ImageCapture.OutputFileOptions.Builder(photoFile).build();
//
//            // 执行拍照
//            imageCapture.takePicture(
//                    outputFileOptions,
//                    ContextCompat.getMainExecutor(context),
//                    new ImageCapture.OnImageSavedCallback() {
//                        @Override
//                        public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
//                            String savedPath = photoFile.getAbsolutePath();
//                            Log.d(TAG, "摄像头 " + cameraId + " 拍照成功: " + savedPath);
//
//                            runOnUiThread(() ->
//                                    Toast.makeText(context,
//                                            "摄像头 " + cameraId + " 拍照完成",
//                                            Toast.LENGTH_SHORT).show());
//
//                            // 拍摄下一个摄像头
//                            currentCameraIndex++;
//                            try {
//                                startSequentialCapture();
//                            } catch (CameraInfoUnavailableException e) {
//                                throw new RuntimeException(e);
//                            }
//                        }
//
//                        @Override
//                        public void onError(@NonNull ImageCaptureException exception) {
//                            Log.e(TAG, "摄像头 " + cameraId + " 拍照失败: " + exception.getMessage(), exception);
//                            Log.e(TAG, "onError:" + exception);
//                            runOnUiThread(() ->
//                                    Toast.makeText(context,
//                                            "摄像头 " + cameraId + " 拍照失败",
//                                            Toast.LENGTH_SHORT).show());
//
//                            currentCameraIndex++;
//                            try {
//                                startSequentialCapture();
//                            } catch (CameraInfoUnavailableException e) {
//                                throw new RuntimeException(e);
//                            }
//                        }
//                    });
//
//        } catch (Exception e) {
//            Log.e(TAG, "绑定摄像头 " + cameraId + " 失败", e);
//            currentCameraIndex++;
//            startSequentialCapture();
//        }
//    }
//
//    @OptIn(markerClass = ExperimentalCamera2Interop.class)
//    private CameraSelector createCameraSelectorForId(String cameraId) {
//        try {
//            // 方法1: 使用 CameraFilter 根据摄像头ID创建选择器
//            CameraSelector.Builder builder = new CameraSelector.Builder();
//            builder.addCameraFilter(cameraInfos -> {
//                List<CameraInfo> filtered = new ArrayList<>();
//                for (CameraInfo info : cameraInfos) {
//                    String infoCameraId = Camera2CameraInfo.from(info).getCameraId();
//
//                    if (cameraId.equals(infoCameraId)) {
//                        filtered.add(info);
//                    }
//                }
//                return filtered;
//            });
//            return builder.build();
//
//        } catch (Exception e) {
//            Log.e(TAG, "方法1失败，尝试方法2", e);
//            return null;
//        }
//    }
//    private File createImageFile(String cameraId) {
//        // 创建时间戳文件名
//        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
//        String fileName = "IMG_" + timeStamp + "_camera_" + cameraId + ".jpg";
//
//        // 获取图片存储目录
//        File storageDir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
//        if (storageDir != null && !storageDir.exists()) {
//            storageDir.mkdirs();
//        }
//        Log.d(TAG, "createImageFileDir:" + storageDir);
//
//        return new File(storageDir, fileName);
//    }
//
//    private void runOnUiThread(Runnable action) {
//        if (context instanceof android.app.Activity) {
//            ((android.app.Activity) context).runOnUiThread(action);
//        }
//    }
//
//    public void release() {
//        if (cameraExecutor != null && !cameraExecutor.isShutdown()) {
//            cameraExecutor.shutdown();
//        }
//        if (cameraProvider != null) {
//            cameraProvider.unbindAll();
//        }
//    }
//
//    private void canCameraCaptureJpeg(String cameraId) {
//        try {
//            CameraManager cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
//            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
//
//            Log.d(TAG, "ID:"+cameraId +",characteristics: "+characteristics.toString());
//            // 检查摄像头支持的输出格式
//            StreamConfigurationMap streamMap = characteristics.get(
//                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
//            if (streamMap != null) {
//                // 检查是否支持JPEG输出
//                Size[] jpegSizes = streamMap.getOutputSizes(ImageFormat.JPEG);
//                if (jpegSizes == null || jpegSizes.length == 0) {
//                    Log.w(TAG, "摄像头 " + cameraId + " 不支持JPEG输出");
//                    return;
//                }else {
//                    Log.w(TAG, "canCameraCaptureJpeg: 可以输出jpeg！");
//                }
//            }
//
//            // 检查摄像头能力
//            int[] capabilities = characteristics.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
//            if (capabilities != null) {
//                boolean supportsBasic = false;
//                for (int capability : capabilities) {
//                    if (capability == CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE) {
//                        supportsBasic = true;
//                        break;
//                    }
//                }
//                if (!supportsBasic) {
//                    Log.w(TAG, "摄像头 " + cameraId + " 不支持基本拍照功能");
//                }else{
//                    Log.w(TAG, "canCameraCaptureJpeg: 支持基本拍照");
//                }
//            }
//
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "无法访问摄像头特性: " + cameraId, e);
//        }
//    }
//
//}
//
//
//
package com.example.truehelloworld;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MultiCameraCapture {
    private static final String TAG = "MultiCameraCapture";
    private static final int MAX_RETRY_COUNT = 1; // 仅重试1次
    private static final long CAMERA_SWITCH_DELAY = 2500; // 切换延迟2.5秒
    private static final long BIND_TO_CAPTURE_DELAY = 800; // 绑定后延迟800ms（确保会话就绪）
    private final ExecutorService cameraExecutor;
    private ProcessCameraProvider cameraProvider;
    private final Context context;
    private int currentCameraIndex = 0;
    private List<String> validCameraIds; // 仅保存支持拍照的摄像头ID
    private int currentRetryCount = 0;

    // 输出模式
    public enum OutputMode {
        SAVE_TO_FILE,    // 保存到本地文件
        SEND_TO_SERVER,  // 发送到服务器
        BOTH             // 两者都做
    }
    private OutputMode outputMode = OutputMode.SAVE_TO_FILE;

    public MultiCameraCapture(Context context) {
        this.context = context;
        this.cameraExecutor = Executors.newSingleThreadExecutor();
        this.validCameraIds = new ArrayList<>();
    }

    /**
     * 设置输出模式
     */
    public void setOutputMode(OutputMode mode) {
        this.outputMode = mode;
    }

    /**
     * 开始所有摄像头拍摄（仅处理支持拍照的摄像头）
     */
    public void captureFromAllCameras() {
        try {
            CameraManager cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            String[] allCameraIds = cameraManager.getCameraIdList();
            if (allCameraIds.length == 0) {
                Toast.makeText(context, "未找到摄像头", Toast.LENGTH_SHORT).show();
                return;
            }
            Log.d(TAG, "设备中找到 " + allCameraIds.length + " 个摄像头，开始过滤有效拍照摄像头");

            // 核心：过滤出仅支持拍照的摄像头
            filterValidPhotoCameras(cameraManager, allCameraIds);
            if (validCameraIds.isEmpty()) {
                Toast.makeText(context, "无可用的拍照摄像头", Toast.LENGTH_SHORT).show();
                return;
            }
            Log.d(TAG, "过滤后有效拍照摄像头数量：" + validCameraIds.size());

            // 初始化 CameraX（必须确保Context是Activity/LifecycleOwner）
            ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
            future.addListener(() -> {
                try {
                    cameraProvider = future.get();
                    currentCameraIndex = 0;
                    currentRetryCount = 0;
                    startSequentialCapture();
                } catch (ExecutionException | InterruptedException e) {
                    Log.e(TAG, "初始化 CameraX 失败", e);
                    Toast.makeText(context, "相机初始化失败", Toast.LENGTH_SHORT).show();
                } catch (CameraInfoUnavailableException e) {
                    throw new RuntimeException(e);
                }
            }, ContextCompat.getMainExecutor(context));

        } catch (CameraAccessException e) {
            Log.e(TAG, "访问摄像头失败", e);
            Toast.makeText(context, "无法访问摄像头", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 过滤出仅支持拍照的摄像头（核心优化点）
     */
    private void filterValidPhotoCameras(CameraManager cameraManager, String[] allCameraIds) throws CameraAccessException {
        for (String cameraId : allCameraIds) {
            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
            // 1. 检查是否支持JPEG输出
            StreamConfigurationMap streamMap = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (streamMap == null) continue;
            Size[] jpegSizes = streamMap.getOutputSizes(ImageFormat.JPEG);
            if (jpegSizes == null || jpegSizes.length == 0) continue;

            // 2. 检查是否具备拍照核心能力
            int[] capabilities = characteristics.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
            boolean isPhotoCapable = false;
            if (capabilities != null) {
                for (int capability : capabilities) {
                    if (capability == CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE ) {
                        isPhotoCapable = true;
                        break;
                    }
                }
            }
            if (!isPhotoCapable) continue;

            // 3. 可选：过滤掉非前后置的特殊摄像头（如深度摄像头）
            Integer lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (lensFacing == null || (lensFacing != CameraCharacteristics.LENS_FACING_BACK && lensFacing != CameraCharacteristics.LENS_FACING_FRONT)) {
                Log.d(TAG, "过滤非前后置摄像头：" + cameraId);
                continue;
            }

            // 符合条件的摄像头加入列表
            validCameraIds.add(cameraId);
            Log.d(TAG, "有效拍照摄像头ID：" + cameraId + "，支持的JPEG分辨率：" + Arrays.toString(jpegSizes));
        }
    }

    private void startSequentialCapture() throws CameraInfoUnavailableException {
        if (currentCameraIndex >= validCameraIds.size()) {
            Toast.makeText(context, "所有有效摄像头拍摄完成", Toast.LENGTH_SHORT).show();
            release();
            return;
        }

        String currentCameraId = validCameraIds.get(currentCameraIndex);
        Log.d(TAG, "开始拍摄摄像头: " + currentCameraId + " (重试次数: " + currentRetryCount + ")");

        // 摄像头切换延迟
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                actuallyCaptureForCamera(currentCameraId);
            } catch (CameraInfoUnavailableException | CameraAccessException e) {
                Log.e(TAG, "拍摄摄像头 " + currentCameraId + " 异常", e);
                resetAndNextCamera();
            }
        }, CAMERA_SWITCH_DELAY);
    }

    /**
     * 核心拍摄逻辑：动态获取摄像头支持的分辨率，避免硬编码
     */
    private void actuallyCaptureForCamera(String cameraId) throws CameraInfoUnavailableException, CameraAccessException {
        // 1. 创建摄像头选择器
        CameraSelector cameraSelector = createCameraSelectorForId(cameraId);
        if (cameraSelector == null) {
            Log.w(TAG, "无法创建选择器，跳过 " + cameraId);
            resetAndNextCamera();
            return;
        }

        // 2. 检查摄像头是否可用
        if (!cameraProvider.hasCamera(cameraSelector)) {
            Log.w(TAG, "摄像头 " + cameraId + " 不可用，跳过");
            resetAndNextCamera();
            return;
        }

        // 3. 动态获取摄像头支持的JPEG分辨率（核心：避免硬编码）
        Size targetSize = getOptimalJpegSize(cameraId);
        if (targetSize == null) {
            Log.w(TAG, "摄像头 " + cameraId + " 无可用JPEG分辨率，跳过");
            resetAndNextCamera();
            return;
        }
        Log.d(TAG, "摄像头 " + cameraId + " 最优拍摄分辨率：" + targetSize.getWidth() + "x" + targetSize.getHeight());

        // 4. 兼容性优先的分辨率策略
        ResolutionSelector resolutionSelector = new ResolutionSelector.Builder()
                .setResolutionStrategy(
                        new ResolutionStrategy(
                                targetSize,
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER // 最宽松的回退规则
                        )
                )
                .build();

        // 5. 简化ImageCapture配置
        ImageCapture imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setResolutionSelector(resolutionSelector)
                .setJpegQuality(80) // 中等质量，提高兼容性
                .build();

        try {
            // 6. 强制解绑所有用例（避免资源冲突）
            cameraProvider.unbindAll();
            Log.d(TAG, "已解绑所有用例，绑定摄像头 " + cameraId);

            // 7. 绑定摄像头（必须确保Context是LifecycleOwner，如Activity）
            cameraProvider.bindToLifecycle((androidx.lifecycle.LifecycleOwner) context,
                    cameraSelector, imageCapture);

            // 8. 延迟拍摄：等待相机会话完全就绪
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    executeTakePicture(imageCapture, cameraId);
                } catch (Exception e) {
                    Log.e(TAG, "拍摄执行异常", e);
                    cameraProvider.unbindAll();
                    resetAndNextCamera();
                }
            }, BIND_TO_CAPTURE_DELAY);

        } catch (Exception e) {
            Log.e(TAG, "摄像头 " + cameraId + " 绑定失败", e);
            cameraProvider.unbindAll();
            resetAndNextCamera();
        }
    }

    /**
     * 动态获取摄像头支持的最优JPEG分辨率（优先选择中等尺寸，平衡画质和兼容性）
     */
    private Size getOptimalJpegSize(String cameraId) throws CameraAccessException {
        CameraManager cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
        StreamConfigurationMap streamMap = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        if (streamMap == null) return null;

        Size[] jpegSizes = streamMap.getOutputSizes(ImageFormat.JPEG);
        if (jpegSizes == null || jpegSizes.length == 0) return null;

        // 排序：按分辨率从大到小
        Arrays.sort(jpegSizes, (a, b) -> {
            long areaA = (long) a.getWidth() * a.getHeight();
            long areaB = (long) b.getWidth() * b.getHeight();
            return Long.compare(areaB, areaA);
        });

        // 选择策略：优先选中等尺寸（100万-500万像素），无则选最小尺寸
        Size optimalSize = jpegSizes[jpegSizes.length - 1]; // 默认最小尺寸
        for (Size size : jpegSizes) {
            long pixelCount = (long) size.getWidth() * size.getHeight();
            if (pixelCount >= 1_000_000 && pixelCount <= 5_000_000) {
                optimalSize = size;
                break;
            }
        }
        return optimalSize;
    }

    /**
     * 执行拍照操作
     */
    private void executeTakePicture(ImageCapture imageCapture, String cameraId) {
        File photoFile = createImageFile(cameraId);
        ImageCapture.OutputFileOptions outputFileOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(
                outputFileOptions,
                ContextCompat.getMainExecutor(context),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        String savedPath = photoFile.getAbsolutePath();
                        Log.d(TAG, "摄像头 " + cameraId + " 拍照成功: " + savedPath);

                        // 根据输出模式处理
                        handleCapturedImage(photoFile, cameraId);

                        runOnUiThread(() ->
                                Toast.makeText(context,
                                        "摄像头 " + cameraId + " 拍照完成",
                                        Toast.LENGTH_SHORT).show());
                        resetAndNextCamera();
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        int errorCode = exception.getImageCaptureError();
                        Log.e(TAG, "摄像头 " + cameraId + " 拍照失败（错误码：" + errorCode + "）", exception);

                        // 仅重试1次
                        if (currentRetryCount < MAX_RETRY_COUNT) {
                            currentRetryCount++;
                            Log.d(TAG, "重试摄像头 " + cameraId + "（" + currentRetryCount + "/" + MAX_RETRY_COUNT + "）");
                            runOnUiThread(() ->
                                    Toast.makeText(context,
                                            "摄像头 " + cameraId + " 重试中...",
                                            Toast.LENGTH_SHORT).show());

                            cameraProvider.unbindAll();
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                try {
                                    startSequentialCapture();
                                } catch (CameraInfoUnavailableException e) {
                                    Log.e(TAG, "重试失败", e);
                                    resetAndNextCamera();
                                }
                            }, 1000);
                        } else {
                            Log.w(TAG, "摄像头 " + cameraId + " 拍摄失败，已跳过");
                            runOnUiThread(() ->
                                    Toast.makeText(context,
                                            "摄像头 " + cameraId + " 拍照失败，已跳过",
                                            Toast.LENGTH_SHORT).show());
                            resetAndNextCamera();
                        }
                    }
                });
    }

    /**
     * 创建摄像头选择器
     */
    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private CameraSelector createCameraSelectorForId(String cameraId) {
        try {
            CameraSelector.Builder builder = new CameraSelector.Builder();
            builder.addCameraFilter(cameraInfos -> {
                List<CameraInfo> filtered = new ArrayList<>();
                for (CameraInfo info : cameraInfos) {
                    try {
                        String infoCameraId = Camera2CameraInfo.from(info).getCameraId();
                        if (cameraId.equals(infoCameraId)) {
                            filtered.add(info);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "过滤摄像头信息失败", e);
                    }
                }
                return filtered;
            });
            return builder.build();
        } catch (Exception e) {
            Log.e(TAG, "创建选择器失败", e);
            return null;
        }
    }

    /**
     * 处理拍摄的图片（根据输出模式）
     */
    private void handleCapturedImage(File photoFile, String cameraId) {
        switch (outputMode) {
            case SAVE_TO_FILE:
                // 已经保存到文件，无需额外操作
                break;
            case SEND_TO_SERVER:
                sendToServer(photoFile, cameraId);
                // 发送后删除本地文件
                if (photoFile.exists()) {
                    photoFile.delete();
                }
                break;
            case BOTH:
                sendToServer(photoFile, cameraId);
                // 保留本地文件
                break;
        }
    }

    /**
     * 发送图片到服务器
     */
    private void sendToServer(File photoFile, String cameraId) {
        try {
            Bitmap bitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
            if (bitmap != null) {
                SocketManager socketManager = SocketManager.getInstance();
                if (socketManager.isConnected()) {
                    socketManager.sendFrame(bitmap, "normal");
                    Log.d(TAG, "已发送摄像头 " + cameraId + " 的图片到服务器");
                } else {
                    Log.w(TAG, "未连接到服务器，无法发送图片");
                    runOnUiThread(() ->
                        Toast.makeText(context, "未连接到服务器", Toast.LENGTH_SHORT).show()
                    );
                }
                bitmap.recycle();
            }
        } catch (Exception e) {
            Log.e(TAG, "发送图片到服务器失败", e);
        }
    }

    /**
     * 创建图片文件（使用APP私有目录，无需权限）
     */
    private File createImageFile(String cameraId) {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "IMG_" + timeStamp + "_camera_" + cameraId + ".jpg";
        File storageDir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        Log.d(TAG, "保存图片路径: " + storageDir + "/" + fileName);
        return new File(storageDir, fileName);
    }

    /**
     * 重置并切换到下一个摄像头
     */
    private void resetAndNextCamera() {
        currentRetryCount = 0;
        currentCameraIndex++;
        try {
            startSequentialCapture();
        } catch (CameraInfoUnavailableException e) {
            Log.e(TAG, "切换下一个摄像头失败", e);
        }
    }

    /**
     * 安全执行UI线程操作
     */
    private void runOnUiThread(Runnable action) {
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).runOnUiThread(action);
        } else {
            new Handler(Looper.getMainLooper()).post(action);
        }
    }

    /**
     * 释放相机资源
     */
    public void release() {
        if (cameraExecutor != null && !cameraExecutor.isShutdown()) {
            cameraExecutor.shutdown();
            Log.d(TAG, "已关闭执行器");
        }
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            Log.d(TAG, "已解绑所有用例");
        }
        validCameraIds.clear();
    }
}