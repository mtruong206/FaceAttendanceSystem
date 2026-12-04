
import time
from pathlib import Path

import cv2
import mediapipe as mp


MODEL_PATH = Path(__file__).resolve().parent / "face_models" / "face_landmarker.task"

BLINK_CLOSED_THRESHOLD = 0.45
BLINK_OPEN_THRESHOLD = 0.25
MIN_BLINK_DURATION = 0.05
MAX_BLINK_DURATION = 0.8
BLINK_COOLDOWN = 0.25


class LivenessError(Exception):
    pass


class BlinkTracker:
    def __init__(self):
        self.closed_since = None
        self.last_blink_time = 0.0
        self.blink_count = 0

    def update(self, left_score: float, right_score: float, timestamp: float = None):
        now = timestamp if timestamp is not None else time.monotonic()

        both_closed = (
            left_score >= BLINK_CLOSED_THRESHOLD
            and right_score >= BLINK_CLOSED_THRESHOLD
        )

        both_open = (
            left_score <= BLINK_OPEN_THRESHOLD
            and right_score <= BLINK_OPEN_THRESHOLD
        )

        blink_detected = False

        if both_closed:
            if self.closed_since is None:
                self.closed_since = now

        elif both_open and self.closed_since is not None:
            duration = now - self.closed_since
            self.closed_since = None

            if (
                MIN_BLINK_DURATION <= duration <= MAX_BLINK_DURATION
                and now - self.last_blink_time >= BLINK_COOLDOWN
            ):
                self.blink_count += 1
                self.last_blink_time = now
                blink_detected = True

        elif self.closed_since is not None:
            if now - self.closed_since > MAX_BLINK_DURATION:
                self.closed_since = None

        return {
            "blink_detected": blink_detected,
            "blink_count": self.blink_count,
            "left_score": float(left_score),
            "right_score": float(right_score),
            "eyes_closed": both_closed,
        }


class FaceBlinkDetector:
    def __init__(self, model_path: Path = MODEL_PATH):
        model_path = Path(model_path)

        if not model_path.exists():
            raise LivenessError(f"Không tìm thấy model: {model_path}")

        base_options = mp.tasks.BaseOptions(
            model_asset_path=str(model_path)
        )

        options = mp.tasks.vision.FaceLandmarkerOptions(
            base_options=base_options,
            running_mode=mp.tasks.vision.RunningMode.VIDEO,
            num_faces=1,
            output_face_blendshapes=True,
            output_facial_transformation_matrixes=False,
        )

        self.landmarker = mp.tasks.vision.FaceLandmarker.create_from_options(
            options
        )
        self.tracker = BlinkTracker()
        self.last_timestamp_ms = -1

    def process(self, frame):
        if frame is None or frame.size == 0:
            raise LivenessError("Khung hình không hợp lệ")

        timestamp_ms = time.monotonic_ns() // 1_000_000

        if timestamp_ms <= self.last_timestamp_ms:
            timestamp_ms = self.last_timestamp_ms + 1

        self.last_timestamp_ms = timestamp_ms

        rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)

        mp_image = mp.Image(
            image_format=mp.ImageFormat.SRGB,
            data=rgb
        )

        result = self.landmarker.detect_for_video(
            mp_image,
            timestamp_ms
        )

        if not result.face_blendshapes:
            return {
                "face_detected": False,
                "blink_detected": False,
                "blink_count": self.tracker.blink_count,
                "left_score": 0.0,
                "right_score": 0.0,
                "eyes_closed": False,
            }

        scores = {
            item.category_name: item.score
            for item in result.face_blendshapes[0]
        }

        left_score = float(scores.get("eyeBlinkLeft", 0.0))
        right_score = float(scores.get("eyeBlinkRight", 0.0))

        blink_result = self.tracker.update(
            left_score,
            right_score
        )

        return {
            "face_detected": True,
            **blink_result,
        }

    def close(self):
        self.landmarker.close()

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc_value, traceback):
        self.close()
