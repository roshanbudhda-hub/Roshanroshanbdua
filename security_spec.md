# MAHI AI Firestore Security Specification

## 1. Data Invariants
1. No PII (email, phone, address) is stored in any Firestore document.
2. Every `/users/{userId}` document and subcollection (`/messages/{messageId}`, `/notes/{noteId}`) is readable and writable exclusively by the authenticated, email-verified user matching `request.auth.uid == userId`.
3. Every subcollection document must have `ownerId == request.auth.uid` and `id == documentId` matching `^[a-zA-Z0-9_\-]+$` (max 128 chars).
4. All timestamps (`createdAt`, `updatedAt`) must equal `request.time` on create/update; `createdAt` and `ownerId` are immutable after creation.
5. Every string field is strictly bounded in length (`content <= 16000`, `body <= 8000`, `title <= 160`) to prevent resource exhaustion.
6. Every document write enforces exact key allowlists (`hasAll` + `hasOnly` on create, `affectedKeys().hasOnly(...)` on update).

## 2. The "Dirty Dozen" Attack Payloads
1. Unauthenticated read/write on `/users/user1`.
2. Unverified email user (`email_verified: false`) writing to `/users/user1`.
3. Cross-user read on `/users/victimUid/messages/msg1` by `attackerUid`.
4. Cross-user list query on `/users/victimUid/notes` by `attackerUid`.
5. Identity spoofing: creating `/users/user1/messages/msg1` with `ownerId: "victimUid"`.
6. Shadow field injection: creating `/users/user1` with extra key `isAdmin: true`.
7. Path ID poisoning: creating `/users/user1/notes/../../evil` or 200-char ID.
8. Client timestamp tampering: creating a message with `createdAt: "2020-01-01T00:00:00Z"` instead of `request.time`.
9. Immutable field mutation: updating `createdAt` or `ownerId` on an existing note.
10. Invalid enum value: setting `preferredLanguage: "fr"` on `/users/user1`.
11. Oversized string payload: creating a message with `content` > 16000 chars.
12. Wrong type update: updating `ttsEnabled` to `"yes"` (string instead of boolean).
