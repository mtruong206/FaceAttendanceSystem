
import cv2

from app.liveness_engine import FaceBlinkDetector


CAMERA_INDEX = 0


def main():
    camera = cv2.VideoCapture(CAMERA_INDEX, cv2.CAP_DSHOW)

    if not camera.isOpened():
        raise RuntimeError("Không thể mở webcam")

    detector = None

    try:
        detector = FaceBlinkDetector()

        print("Đưa khuôn mặt vào giữa khung hình.")
        print("Nháy mắt tự nhiên để kiểm tra.")
        print("Nhấn Q để thoát.")

        while True:
            success, frame = camera.read()

            if not success:
                print("Không đọc được hình ảnh từ webcam.")
                break

            result = detector.process(frame)

            if result["face_detected"]:
                status = (
                    f"Left: {result['left_score']:.2f}  "
                    f"Right: {result['right_score']:.2f}  "
                    f"Blinks: {result['blink_count']}"
                )
                color = (0, 255, 0)

                if result["blink_detected"]:
                    print(
                        f"Phat hien nhay mat! "
                        f"Tong: {result['blink_count']}"
                    )
            else:
                status = "Khong tim thay khuon mat"
                color = (0, 0, 255)

            cv2.putText(
                frame,
                status,
                (20, 40),
                cv2.FONT_HERSHEY_SIMPLEX,
                0.65,
                color,
                2
            )

            cv2.imshow("Face Blink Detection Test", frame)

            if cv2.waitKey(1) & 0xFF == ord("q"):
                break

    except KeyboardInterrupt:
        print("\nDa nhan lenh dung chuong trinh.")

    finally:
        if detector is not None:
            detector.close()

        camera.release()
        cv2.destroyAllWindows()

        if detector is not None:
            print(
                f"Tong so lan nhay mat: "
                f"{detector.tracker.blink_count}"
            )

        print("Da dong webcam.")


if __name__ == "__main__":
    main()
