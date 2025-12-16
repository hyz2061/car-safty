# 智驾护航 - 真实疲劳检测后端
# 使用 OpenCV + MediaPipe + Flask-SocketIO

import cv2
import mediapipe as mp
import numpy as np
import base64
import time
import threading
from collections import deque
from flask import Flask
from flask_socketio import SocketIO

app = Flask(__name__)
app.config['SECRET_KEY'] = 'secret!'
socketio = SocketIO(app, cors_allowed_origins="*")

# MediaPipe Face Mesh 初始化
mp_face_mesh = mp.solutions.face_mesh
face_mesh = mp_face_mesh.FaceMesh(
    max_num_faces=1,
    refine_landmarks=True,
    min_detection_confidence=0.5,
    min_tracking_confidence=0.5
)

# 眼睛关键点索引 (MediaPipe Face Mesh)
# 左眼
LEFT_EYE = [362, 385, 387, 263, 373, 380]
# 右眼
RIGHT_EYE = [33, 160, 158, 133, 153, 144]

# PERCLOS 计算参数
EAR_THRESHOLD = 0.2  # 眼睛闭合阈值
PERCLOS_WINDOW = 60  # 计算窗口（帧数，约2秒@30fps）
eye_states = deque(maxlen=PERCLOS_WINDOW)  # 存储眼睛状态历史

# 连续闭眼检测
CLOSED_FRAMES_THRESHOLD = 15  # 连续闭眼帧数阈值
consecutive_closed_frames = 0


def calculate_ear(landmarks, eye_indices, frame_w, frame_h):
    """计算眼睛纵横比 (Eye Aspect Ratio)"""
    points = []
    for idx in eye_indices:
        x = int(landmarks[idx].x * frame_w)
        y = int(landmarks[idx].y * frame_h)
        points.append((x, y))

    # 计算垂直距离
    vertical_1 = np.linalg.norm(np.array(points[1]) - np.array(points[5]))
    vertical_2 = np.linalg.norm(np.array(points[2]) - np.array(points[4]))

    # 计算水平距离
    horizontal = np.linalg.norm(np.array(points[0]) - np.array(points[3]))

    # EAR = (垂直距离1 + 垂直距离2) / (2 * 水平距离)
    if horizontal == 0:
        return 0.3
    ear = (vertical_1 + vertical_2) / (2.0 * horizontal)
    return ear


def calculate_perclos():
    """计算 PERCLOS 值（眼睛闭合时间百分比）"""
    if len(eye_states) == 0:
        return 0
    closed_count = sum(1 for state in eye_states if state == 'closed')
    return round((closed_count / len(eye_states)) * 100, 1)


def get_fatigue_status(perclos, consecutive_closed):
    """根据 PERCLOS 和连续闭眼判断疲劳状态"""
    if consecutive_closed >= CLOSED_FRAMES_THRESHOLD:
        return '危险：闭眼过久！'
    elif perclos >= 40:
        return '重度疲劳'
    elif perclos >= 25:
        return '中度疲劳'
    elif perclos >= 15:
        return '轻度疲劳'
    else:
        return '正常'


def frame_to_base64(frame):
    """将 OpenCV 帧转换为 base64 字符串"""
    _, buffer = cv2.imencode('.jpg', frame, [cv2.IMWRITE_JPEG_QUALITY, 70])
    return f"data:image/jpeg;base64,{base64.b64encode(buffer).decode('utf-8')}"


def process_frame(frame):
    """处理单帧图像，返回检测结果"""
    global consecutive_closed_frames

    frame_h, frame_w = frame.shape[:2]
    rgb_frame = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)

    # 人脸检测
    results = face_mesh.process(rgb_frame)

    ear = 0.3  # 默认值
    eye_status = 'unknown'

    if results.multi_face_landmarks:
        landmarks = results.multi_face_landmarks[0].landmark

        # 计算双眼 EAR
        left_ear = calculate_ear(landmarks, LEFT_EYE, frame_w, frame_h)
        right_ear = calculate_ear(landmarks, RIGHT_EYE, frame_w, frame_h)
        ear = (left_ear + right_ear) / 2.0

        # 判断眼睛状态
        if ear < EAR_THRESHOLD:
            eye_status = 'closed'
            consecutive_closed_frames += 1
        else:
            eye_status = 'open'
            consecutive_closed_frames = 0

        # 记录眼睛状态
        eye_states.append(eye_status)

        # 在画面上绘制眼睛关键点
        for eye_indices in [LEFT_EYE, RIGHT_EYE]:
            for idx in eye_indices:
                x = int(landmarks[idx].x * frame_w)
                y = int(landmarks[idx].y * frame_h)
                cv2.circle(frame, (x, y), 2, (0, 255, 0), -1)

        # 绘制 EAR 值
        cv2.putText(frame, f'EAR: {ear:.2f}', (10, 30),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 255, 0), 2)
    else:
        # 未检测到人脸
        cv2.putText(frame, 'No Face Detected', (10, 30),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 0, 255), 2)

    # 计算 PERCLOS
    perclos = calculate_perclos()

    # 获取疲劳状态
    status = get_fatigue_status(perclos, consecutive_closed_frames)

    # 在画面上绘制状态信息
    color = (0, 255, 0) if status == '正常' else (0, 165, 255) if '轻度' in status else (0, 0, 255)
    cv2.putText(frame, f'PERCLOS: {perclos}%', (10, 60),
                cv2.FONT_HERSHEY_SIMPLEX, 0.7, color, 2)
    cv2.putText(frame, f'Status: {status}', (10, 90),
                cv2.FONT_HERSHEY_SIMPLEX, 0.7, color, 2)

    return frame, perclos, status


# 摄像头捕获线程
camera_running = False
cap = None

# Android 设备连接状态
android_connected = False
android_frame_source = 'none'  # 'none', 'special', 'normal', 'both'


def process_android_frame(frame_data, camera_type='normal'):
    """处理来自 Android 的帧数据"""
    try:
        # 解码 base64 图像
        if ',' in frame_data:
            frame_data = frame_data.split(',')[1]

        img_bytes = base64.b64decode(frame_data)
        nparr = np.frombuffer(img_bytes, np.uint8)
        frame = cv2.imdecode(nparr, cv2.IMREAD_COLOR)

        if frame is None:
            return None

        # 处理帧（疲劳检测）
        processed_frame, perclos, status = process_frame(frame)

        # 转换为 base64 并返回
        frame_base64 = frame_to_base64(processed_frame)

        return {
            'image': frame_base64,
            'perclos': perclos,
            'status': status,
            'source': f'android_{camera_type}'
        }
    except Exception as e:
        print(f"处理 Android 帧失败: {e}", flush=True)
        return None


def camera_thread():
    """摄像头捕获和处理线程"""
    global camera_running, cap
    import sys

    print("正在打开摄像头...", flush=True)
    # 使用 DirectShow 后端 (Windows 推荐)
    cap = cv2.VideoCapture(0, cv2.CAP_DSHOW)
    if not cap.isOpened():
        print("错误：无法打开摄像头！请检查摄像头是否连接或被其他程序占用", flush=True)
        return

    # 设置摄像头参数
    cap.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
    cap.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)
    cap.set(cv2.CAP_PROP_FPS, 30)

    print("摄像头已启动，开始检测...", flush=True)
    camera_running = True
    frame_count = 0

    while camera_running:
        ret, frame = cap.read()
        if not ret:
            print("警告：无法读取摄像头帧", flush=True)
            time.sleep(0.1)
            continue

        # 处理帧
        processed_frame, perclos, status = process_frame(frame)

        # 转换为 base64 并发送
        frame_base64 = frame_to_base64(processed_frame)

        data = {
            'image': frame_base64,
            'perclos': perclos,
            'status': status
        }
        socketio.emit('server_frame', data)

        frame_count += 1
        if frame_count % 30 == 0:  # 每30帧输出一次状态
            print(f"[运行中] 已处理 {frame_count} 帧, PERCLOS: {perclos}%, 状态: {status}", flush=True)

        # 控制帧率（约 15 FPS 发送到前端）
        time.sleep(0.066)

    if cap:
        cap.release()
    print("摄像头已关闭", flush=True)


@socketio.on('connect')
def handle_connect():
    print('客户端已连接', flush=True)


@socketio.on('disconnect')
def handle_disconnect():
    global android_connected
    android_connected = False
    print('客户端已断开', flush=True)


# ============ Android 设备相关事件 ============

@socketio.on('android_connect')
def handle_android_connect(data):
    """Android 设备连接"""
    global android_connected
    android_connected = True
    device_info = data.get('device', 'Unknown')
    print(f'Android 设备已连接: {device_info}', flush=True)
    socketio.emit('android_status', {'connected': True, 'device': device_info})


@socketio.on('android_frame')
def handle_android_frame(data):
    """接收 Android 发送的摄像头帧"""
    camera_type = data.get('camera_type', 'normal')  # 'special' 或 'normal'
    frame_data = data.get('image', '')

    if not frame_data:
        return

    # 处理帧
    result = process_android_frame(frame_data, camera_type)

    if result:
        # 发送处理后的帧给前端
        socketio.emit('server_frame', result)


@socketio.on('android_multi_frame')
def handle_android_multi_frame(data):
    """接收 Android 发送的多摄像头帧"""
    frames = data.get('frames', [])

    for frame_info in frames:
        camera_type = frame_info.get('camera_type', 'normal')
        camera_id = frame_info.get('camera_id', 'unknown')
        frame_data = frame_info.get('image', '')

        if not frame_data:
            continue

        result = process_android_frame(frame_data, camera_type)

        if result:
            result['camera_id'] = camera_id
            socketio.emit('server_frame', result)


if __name__ == '__main__':
    print('=' * 50)
    print('智驾护航 - 疲劳检测后端服务器')
    print('=' * 50)
    print('功能：')
    print('  - 实时摄像头采集')
    print('  - MediaPipe 人脸关键点检测')
    print('  - EAR (眼睛纵横比) 计算')
    print('  - PERCLOS 疲劳指数计算')
    print('=' * 50)
    print('服务器启动在 http://localhost:5001')
    print('按 Ctrl+C 停止服务器')
    print('=' * 50, flush=True)

    # 启动摄像头线程
    thread = threading.Thread(target=camera_thread, daemon=True)
    thread.start()

    try:
        socketio.run(app, host='0.0.0.0', port=5001, debug=False)
    finally:
        camera_running = False
        if cap:
            cap.release()
