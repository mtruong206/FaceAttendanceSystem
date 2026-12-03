import base64
import getpass
import json
import urllib.error
import urllib.request
from pathlib import Path

BASE_URL = "http://127.0.0.1:8000"
EMAIL = input("Email sinh vien thu: ").strip()
FACE_DIR = Path(r"D:\FaceTest")
ENV_FILE = Path(__file__).resolve().parent.parent / ".env"
EXTENSIONS = {".jpg", ".jpeg", ".png"}
LATITUDE = 10.8049
LONGITUDE = 106.71678
ACCURACY = 10.0


def read_api_key():
    for line in ENV_FILE.read_text(encoding="utf-8").splitlines():
        if line.startswith("FIREBASE_WEB_API_KEY"):
            return line.split("=", 1)[1].strip().strip('"').strip("'")
    raise SystemExit("Khong thay FIREBASE_WEB_API_KEY trong .env")


def request_json(url, payload=None, token=None):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(url, data=data, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8")
        try:
            return e.code, json.loads(body)
        except json.JSONDecodeError:
            return e.code, body


def sign_in(password):
    url = (
        "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="
        + read_api_key()
    )
    status, body = request_json(
        url, {"email": EMAIL, "password": password, "returnSecureToken": True}
    )
    if status != 200:
        raise SystemExit("Dang nhap that bai: " + str(body))
    return body["idToken"]


def choose_session(token):
    status, body = request_json(BASE_URL + "/student/schedule", token=token)
    if status != 200:
        raise SystemExit("Lay lich hoc loi: " + str(body))
    sessions = body["sessions"]
    if not sessions:
        raise SystemExit("Khong co buoi hoc nao")
    for i, s in enumerate(sessions, 1):
        print(
            i,
            s["sessionId"],
            "| lop:", s["className"],
            "| trang thai:", s["status"],
            "| khung gio:", s["windowState"],
            "| da diem danh:", s["attendanceStatus"],
            "| canCheckIn:", s["canCheckIn"],
        )
    index = int(input("Chon so thu tu buoi hoc: "))
    return sessions[index - 1]["sessionId"]


def choose_image():
    files = sorted(p for p in FACE_DIR.iterdir() if p.suffix.lower() in EXTENSIONS)
    for i, p in enumerate(files, 1):
        print(i, p.name)
    index = int(input("Chon so thu tu 1 anh de diem danh: "))
    return files[index - 1]


def main():
    token = sign_in(getpass.getpass("Mat khau " + EMAIL + ": "))
    session_id = choose_session(token)
    image = base64.b64encode(choose_image().read_bytes()).decode("ascii")
    payload = {
        "latitude": LATITUDE,
        "longitude": LONGITUDE,
        "accuracyMeters": ACCURACY,
        "isMockLocation": False,
        "faceImage": image,
    }
    status, body = request_json(
        BASE_URL + "/student/sessions/" + session_id + "/check-in", payload, token
    )
    print("CHECK-IN:", status)
    print(json.dumps(body, ensure_ascii=False, indent=2))


main()