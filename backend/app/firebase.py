import os
import firebase_admin

from firebase_admin import credentials, firestore
from dotenv import load_dotenv

# Đọc cấu hình từ file .env
load_dotenv()

# Lấy đường dẫn Service Account
credential_path = os.getenv("FIREBASE_CREDENTIALS")

if not credential_path:
    raise ValueError("Chưa cấu hình FIREBASE_CREDENTIALS trong file .env")

# Khởi tạo Firebase Admin SDK
if not firebase_admin._apps:
    credential = credentials.Certificate(credential_path)
    firebase_admin.initialize_app(credential)

# Kết nối Cloud Firestore
db = firestore.client()
