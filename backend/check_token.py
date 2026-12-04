import base64
import getpass
import json
import os
import time

import firebase_admin
import requests

from firebase_admin import auth

from app.firebase import db


def read_api_key():
    value = os.getenv("FIREBASE_WEB_API_KEY")
    if value:
        return value
    env_path = os.path.join(os.path.dirname(__file__), ".env")
    if os.path.exists(env_path):
        with open(env_path, encoding="utf-8") as env_file:
            for line in env_file:
                if line.startswith("FIREBASE_WEB_API_KEY"):
                    return line.split("=", 1)[1].strip().strip('"').strip("'")
    raise SystemExit("Khong tim thay FIREBASE_WEB_API_KEY")


API_KEY = read_api_key()

email = input("Email Admin: ")
password = getpass.getpass("Mat khau Admin: ")

response = requests.post(
    f"https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key={API_KEY}",
    json={
        "email": email,
        "password": password,
        "returnSecureToken": True
    },
    timeout=15
)

token = response.json()["idToken"]

payload = token.split(".")[1]
payload += "=" * (-len(payload) % 4)
claims = json.loads(base64.urlsafe_b64decode(payload))

print("Du an cua token (aud):", claims.get("aud"))
print("Du an cua Service Account:", firebase_admin.get_app().project_id)
print("May chay truoc/sau Google (giay):", int(time.time()) - claims.get("iat"))

try:
    decoded = auth.verify_id_token(token)
    print("KET QUA: xac minh THANH CONG, uid =", decoded.get("uid"))

except Exception as error:
    print("KET QUA: xac minh THAT BAI")
    print(type(error).__name__, "-", error)