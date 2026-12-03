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


def choose_images():
    files = sorted(p for p in FACE_DIR.iterdir() if p.suffix.lower() in EXTENSIONS)
    for i, p in enumerate(files, 1):
        print(i, p.name)
    raw = input("Nhap 3-5 so thu tu anh cua CUNG MOT nguoi (cach nhau bang dau cach): ")
    picked = [files[int(n) - 1] for n in raw.split()]
    if not 3 <= len(picked) <= 5:
        raise SystemExit("Can chon tu 3 den 5 anh")
    return picked


def main():
    token = sign_in(getpass.getpass("Mat khau " + EMAIL + ": "))
    images = [
        base64.b64encode(p.read_bytes()).decode("ascii") for p in choose_images()
    ]
    status, body = request_json(
        BASE_URL + "/student/face/enroll", {"images": images}, token
    )
    print("ENROLL:", status)
    print(json.dumps(body, ensure_ascii=False, indent=2))
    status, body = request_json(BASE_URL + "/student/face/status", token=token)
    print("STATUS:", status)
    print(json.dumps(body, ensure_ascii=False, indent=2))


main()