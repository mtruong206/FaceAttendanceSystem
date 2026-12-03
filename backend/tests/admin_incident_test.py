import getpass
import json
import os
import urllib.error
import urllib.request


BASE_URL = "http://127.0.0.1:8000"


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


def sign_in(api_key, email, password):
    url = (
        "https://identitytoolkit.googleapis.com/v1/"
        "accounts:signInWithPassword?key=" + api_key
    )

    status, data = call(
        "POST",
        url,
        {
            "email": email,
            "password": password,
            "returnSecureToken": True
        }
    )

    if status != 200:
        raise SystemExit("LOGIN FAILED: " + json.dumps(data))

    return data["idToken"]


def show(label, status, data):
    print(label, "->", status)
    print(json.dumps(data))
    print()


def brief_list(data):
    if not isinstance(data, dict) or "reports" not in data:
        return data

    return {
        "total": data["total"],
        "counts": data["counts"],
        "reportIds": [item["reportId"] for item in data["reports"]]
    }


def brief_report(data):
    if not isinstance(data, dict) or "reportId" not in data:
        return data

    keys = [
        "reportId",
        "status",
        "adminNote",
        "handledByName",
        "reporterName",
        "reporterRole",
        "reporterCode",
        "updatedAt"
    ]

    return {key: data.get(key) for key in keys}


def main():
    api_key = load_env_value("FIREBASE_WEB_API_KEY")

    if not api_key:
        raise SystemExit("Khong tim thay FIREBASE_WEB_API_KEY trong .env")

    email = input("Email Admin: ").strip()
    password = getpass.getpass("Mat khau: ")
    token = sign_in(api_key, email, password)

    status, data = call("GET", BASE_URL + "/admin/incidents", token=token)
    show("1. TAT CA BAO CAO (mong doi 200, total 2)", status, brief_list(data))

    status, data = call(
        "GET",
        BASE_URL + "/admin/incidents?status=received",
        token=token
    )
    show("2. LOC received (mong doi 200)", status, brief_list(data))

    status, data = call(
        "PUT",
        BASE_URL + "/admin/incidents/RP-2026-001",
        {
            "status": "processing",
            "adminNote": "Da tiep nhan, dang kiem tra camera."
        },
        token
    )
    show("3. CHUYEN RP-2026-001 SANG processing (mong doi 200)", status, brief_report(data))

    status, data = call(
        "GET",
        BASE_URL + "/admin/incidents?status=processing",
        token=token
    )
    show("4. LOC processing (mong doi 1 bao cao)", status, brief_list(data))

    status, data = call(
        "PUT",
        BASE_URL + "/admin/incidents/RP-2026-001",
        {"status": "done"},
        token
    )
    show("5. TRANG THAI SAI (mong doi 422)", status, "bo qua noi dung")

    status, data = call(
        "PUT",
        BASE_URL + "/admin/incidents/RP-2026-999",
        {"status": "resolved"},
        token
    )
    show("6. MA KHONG TON TAI (mong doi 404)", status, data)

    status, data = call(
        "GET",
        BASE_URL + "/admin/incidents?status=abc",
        token=token
    )
    show("7. LOC SAI (mong doi 400)", status, data)

    status, data = call(
        "GET",
        BASE_URL + "/admin/incidents/RP-2026-001",
        token=token
    )
    show("8. CHI TIET RP-2026-001 (mong doi 200)", status, brief_report(data))


main()