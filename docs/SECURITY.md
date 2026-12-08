# Security Architecture

- **No Secrets in APK:** API keys and JWT secrets live strictly on the backend server via `.env`.
- **Authentication:** Passwords hashed with PBKDF2-SHA256; JWT tokens include `jti` for revocation on logout.
- **User Isolation:** Conversations, documents, memories, and Qdrant vectors filter by authenticated `user_id`.
- **Android Storage & Permissions:** Zero broad storage permissions; uses Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`).
