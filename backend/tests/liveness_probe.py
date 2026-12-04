import statistics
import sys
import time

import cv2

from app import face_engine

try:
    import winsound
except ImportError:
    winsound = None

COUNTDOWN = 3
SAMPLE_SECONDS = 4.0
WINDOW = 10
MAX_SPREAD = 0.03

PHASES = [
    ("straight", "Nhin thang vao camera"),
    ("left", "Quay dau sang TRAI cua ban, tu nhien khoang 30 do"),
    ("right", "Quay dau sang PHAI cua ban, tu nhien khoang 30 do"),
    ("left_big", "Quay dau sang TRAI that manh, khoang 45 do"),
    ("photo_straight", "TUY CHON: cam anh mat cua ban (anh in hoac man hinh dien thoai), de thang truoc camera"),
    ("photo_rotated", "TUY CHON: van tam anh do xoay sang TRAI khoang 30 do, giu nguyen anh"),
]


def beep(freq, ms):
    if winsound is not None:
        winsound.Beep(freq, ms)
    else:
        print("\a", end="", flush=True)


def open_camera(index):
    camera = cv2.VideoCapture(index, cv2.CAP_DSHOW)
    if not camera.isOpened():
        raise SystemExit("Khong mo duoc camera. Hay tat may ao Android roi chay lai.")
    for _ in range(15):
        camera.read()
    return camera


def yaw_eye(face):
    right_eye_x = float(face[4])
    left_eye_x = float(face[6])
    nose_x = float(face[8])
    eye_distance = abs(left_eye_x - right_eye_x)
    if eye_distance < 1e-6:
        return 0.0
    return (nose_x - (right_eye_x + left_eye_x) / 2.0) / eye_distance


def yaw_width(face):
    width = float(face[2])
    if width < 1e-6:
        return 0.0
    return (float(face[8]) - (float(face[4]) + float(face[6])) / 2.0) / width


def collect(camera):
    for _ in range(5):
        camera.grab()
    records = []
    missed = 0
    end = time.time() + SAMPLE_SECONDS
    while time.time() < end:
        ok, frame = camera.read()
        if not ok:
            continue
        faces = face_engine.detect_faces(frame)
        if len(faces) == 1:
            face = faces[0]
            records.append((frame, yaw_eye(face), yaw_width(face), float(face[2])))
        else:
            missed += 1
    return records, missed


def pick_window(records):
    if len(records) < WINDOW:
        return None
    candidates = []
    for start in range(len(records) - WINDOW + 1):
        values = [item[2] for item in records[start:start + WINDOW]]
        candidates.append((start, max(values) - min(values), statistics.median(values)))
    stable = [item for item in candidates if item[1] <= MAX_SPREAD]
    if stable:
        return max(stable, key=lambda item: abs(item[2]))
    return min(candidates, key=lambda item: item[1])


def main():
    index = int(sys.argv[1]) if len(sys.argv) > 1 else 0
    camera = open_camera(index)
    reference = None
    try:
        for name, instruction in PHASES:
            answer = input(
                f"\n[{name}] {instruction}\n"
                "Bam Enter de bat dau (go s roi Enter de bo qua): "
            ).strip().lower()
            if answer == "s":
                continue
            for second in range(COUNTDOWN, 0, -1):
                print(f"  {second}...", flush=True)
                beep(600, 200)
                time.sleep(0.8)
            print("  GIU YEN! dang do...", flush=True)
            beep(1200, 300)
            records, missed = collect(camera)
            beep(900, 300)
            timeline = " ".join(str(round(item[2] * 100)) for item in records)
            print(f"  yaw_rong x100 theo thoi gian: {timeline}")
            best = pick_window(records)
            if best is None:
                print(f"  -> chi co {len(records)} khung co mat, mat {missed} khung")
                continue
            start, spread, _ = best
            window = records[start:start + WINDOW]
            eye_values = [item[1] for item in window]
            width_values = [item[2] for item in window]
            sizes = [item[3] for item in window]
            sim_text = "khong lay duoc dac trung"
            try:
                embedding = face_engine.extract_embedding(window[WINDOW // 2][0])
                if reference is None:
                    reference = embedding
                    sim_text = "anh goc"
                else:
                    score = face_engine.cosine_similarity(reference, embedding)
                    sim_text = f"giong anh goc {score:.3f}"
            except face_engine.FaceError as error:
                sim_text = f"loi: {error.message}"
            print(
                f"  -> {len(records)} khung co mat, {missed} khung mat | "
                f"yaw_mat trung vi {statistics.median(eye_values):+.3f} "
                f"(min {min(eye_values):+.3f} max {max(eye_values):+.3f}) | "
                f"yaw_rong trung vi {statistics.median(width_values):+.3f} "
                f"dao dong {spread:.3f} | rong mat {statistics.median(sizes):.0f}px | {sim_text}"
            )
    finally:
        camera.release()


if __name__ == "__main__":
    main()
