import getpass
import json
import os
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone


BASE_URL = "http://127.0.0.1:8000"
EMAIL = input("Email sinh vien thu: ").strip()
VIETNAM_TIME = timezone(timedelta(hours=7))


def load_env_value(name):
    value = os.environ.get(name)

    if value:
        return value

    env_path = os.path.join(
        os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
        ".env"
    )

    with open(env_path, encoding="utf-8") as env_file:
        for line in env_file:
            line = line.strip()

            if line.startswith(name + "="):
                value = line.split("=", 1)[1].strip()
                return value.strip('"').strip("'")

    return None


def call(method, url, body=None, token=None):
    data = None

    if body is not None:
        data = json.dumps(body).encode("utf-8")

    request = urllib.request.Request(url, data=data, method=method)
    request.add_header("Content-Type", "application/json")

    if token:
        request.add_header("Authorization", "Bearer " + token)

    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, json.loads(response.read().decode("utf-8"))

    except urllib.error.HTTPError as error:
        raw = error.read().decode("utf-8")

        try:
            return error.code, json.loads(raw)
        except ValueError:
            return error.code, raw


def sign_in(api_key, password):
    url = (
        "https://identitytoolkit.googleapis.com/v1/"
        "accounts:signInWithPassword?key=" + api_key
    )

    status, data = call(
        "POST",
        url,
        {
            "email": EMAIL,
            "password": password,
            "returnSecureToken": True
        }
    )

    if status != 200:
        raise SystemExit("LOGIN FAILED: " + json.dumps(data))

    return data["idToken"]


def summary(report):
    keys = [
        "reportId",
        "incidentType",
        "severity",
        "status",
        "classId",
        "sessionId",
        "occurredAt",
        "createdAt"
    ]

    return {key: report.get(key) for key in keys}


def show(label, status, data):
    print(label, "->", status)
    print(json.dumps(data))
    print()


def main():
    api_key = load_env_value("FIREBASE_WEB_API_KEY")

    if not api_key:
        raise SystemExit("Khong tim thay FIREBASE_WEB_API_KEY trong .env")

    password = getpass.getpass("Mat khau " + EMAIL + ": ")
    token = sign_in(api_key, password)

    occurred = datetime.now(VIETNAM_TIME) - timedelta(minutes=10)

    status, created = call(
        "POST",
        BASE_URL + "/incidents",
        {
            "incidentType": "face_not_recognized",
            "title": "Khong nhan dien khi diem danh",
            "description": "Mo camera nhung ung dung bao chua nhan dien, da thu lai 3 lan.",
            "occurredAt": occurred.isoformat(),
            "sessionId": "BH-CS201-FACETEST"
        },
        token
    )

    if status == 201:
        show("1. GUI BAO CAO (mong doi 201)", status, summary(created))
    else:
        show("1. GUI BAO CAO (mong doi 201)", status, created)

    status, data = call(
        "POST",
        BASE_URL + "/incidents",
        {
            "incidentType": "other",
            "title": "   ",
            "description": "abc"
        },
        token
    )
    show("2. TIEU DE RONG (mong doi 422)", status, data.get("detail") if isinstance(data, dict) else data)

    future = datetime.now(VIETNAM_TIME) + timedelta(hours=2)

    status, data = call(
        "POST",
        BASE_URL + "/incidents",
        {
            "incidentType": "other",
            "title": "Thoi gian tuong lai",
            "description": "abc",
            "occurredAt": future.isoformat()
        },
        token
    )
    show("3. THOI GIAN TUONG LAI (mong doi 400)", status, data)

    status, data = call("GET", BASE_URL + "/incidents/mine", token=token)

    if status == 200:
        show(
            "4. DANH SACH CUA TOI (mong doi 200)",
            status,
            {
                "total": data["total"],
                "reportIds": [item["reportId"] for item in data["reports"]]
            }
        )
    else:
        show("4. DANH SACH CUA TOI (mong doi 200)", status, data)

    if status == 200 and data["reports"]:
        report_id = data["reports"][0]["reportId"]

        status, detail = call(
            "GET",
            BASE_URL + "/incidents/" + report_id,
            token=token
        )
        show("5. XEM CHI TIET " + report_id + " (mong doi 200)", status, detail)

    status, data = call(
        "GET",
        BASE_URL + "/incidents/RP-2026-999",
        token=token
    )
    show("6. MA KHONG TON TAI (mong doi 404)", status, data)


main()