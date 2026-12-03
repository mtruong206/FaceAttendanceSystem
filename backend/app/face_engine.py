import threading
from pathlib import Path

import cv2
import numpy as np

MODEL_DIR = Path(__file__).resolve().parent / "face_models"
DETECTOR_MODEL = MODEL_DIR / "face_detection_yunet_2023mar.onnx"
RECOGNIZER_MODEL = MODEL_DIR / "face_recognition_sface_2021dec.onnx"

MAX_SIDE = 1280
DETECT_SCORE = 0.85
MIN_FACE_SIZE = 80
MATCH_THRESHOLD = 0.363

_lock = threading.Lock()
_detector = None
_recognizer = None


class FaceError(Exception):
    def __init__(self, code: str, message: str):
        super().__init__(message)
        self.code = code
        self.message = message


def _get_detector():
    global _detector
    if _detector is None:
        _detector = cv2.FaceDetectorYN.create(
            str(DETECTOR_MODEL), "", (320, 320), DETECT_SCORE, 0.3, 5000
        )
    return _detector


def _get_recognizer():
    global _recognizer
    if _recognizer is None:
        _recognizer = cv2.FaceRecognizerSF.create(str(RECOGNIZER_MODEL), "")
    return _recognizer


def decode_image(data: bytes) -> np.ndarray:
    if not data:
        raise FaceError("empty_image", "Ảnh rỗng")
    array = np.frombuffer(data, dtype=np.uint8)
    image = cv2.imdecode(array, cv2.IMREAD_COLOR)
    if image is None:
        raise FaceError("invalid_image", "Không đọc được ảnh")
    height, width = image.shape[:2]
    longest = max(height, width)
    if longest > MAX_SIDE:
        scale = MAX_SIDE / longest
        image = cv2.resize(
            image,
            (int(width * scale), int(height * scale)),
            interpolation=cv2.INTER_AREA,
        )
    return image


def detect_faces(image: np.ndarray) -> list:
    height, width = image.shape[:2]
    with _lock:
        detector = _get_detector()
        detector.setInputSize((width, height))
        _, faces = detector.detect(image)
    if faces is None:
        return []
    return list(faces)


def extract_embedding(image: np.ndarray) -> np.ndarray:
    faces = detect_faces(image)
    if not faces:
        raise FaceError("no_face", "Không tìm thấy khuôn mặt trong ảnh")
    if len(faces) > 1:
        raise FaceError("multiple_faces", "Có nhiều hơn một khuôn mặt trong ảnh")
    face = faces[0]
    if min(float(face[2]), float(face[3])) < MIN_FACE_SIZE:
        raise FaceError("face_too_small", "Khuôn mặt quá nhỏ, hãy đưa camera lại gần hơn")
    with _lock:
        recognizer = _get_recognizer()
        aligned = recognizer.alignCrop(image, face)
        feature = recognizer.feature(aligned)
    return feature.flatten().astype(np.float32)


def mean_embedding(embeddings: list) -> np.ndarray:
    stacked = np.stack(embeddings)
    mean = stacked.mean(axis=0)
    return mean.astype(np.float32)


def cosine_similarity(a: np.ndarray, b: np.ndarray) -> float:
    denominator = float(np.linalg.norm(a) * np.linalg.norm(b))
    if denominator == 0.0:
        return 0.0
    return float(np.dot(a, b) / denominator)


def is_match(score: float) -> bool:
    return score >= MATCH_THRESHOLD