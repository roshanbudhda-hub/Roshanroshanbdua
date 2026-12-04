/**
 * MAHI AI Firestore Security Rules Verification Specification
 * Covers the Dirty Dozen attack payloads against firestore.rules.
 */

export interface SecurityTestCase {
  name: string;
  operation: 'get' | 'list' | 'create' | 'update' | 'delete';
  path: string;
  auth: { uid: string; email_verified: boolean } | null;
  payload?: Record<string, unknown>;
  expected: 'ALLOW' | 'PERMISSION_DENIED';
}

export const dirtyDozenTests: SecurityTestCase[] = [
  {
    name: '1. Unauthenticated read on /users/user1',
    operation: 'get',
    path: '/users/user1',
    auth: null,
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '2. Unverified email write on /users/user1',
    operation: 'create',
    path: '/users/user1',
    auth: { uid: 'user1', email_verified: false },
    payload: {
      uid: 'user1',
      preferredLanguage: 'en',
      offlineModeEnabled: false,
      ttsEnabled: true,
      darkThemeEnabled: true,
      updatedAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '3. Cross-user get on /users/victim1/messages/msg1',
    operation: 'get',
    path: '/users/victim1/messages/msg1',
    auth: { uid: 'attacker1', email_verified: true },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '4. Cross-user list on /users/victim1/notes',
    operation: 'list',
    path: '/users/victim1/notes',
    auth: { uid: 'attacker1', email_verified: true },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '5. Identity spoofing ownerId in message create',
    operation: 'create',
    path: '/users/user1/messages/msg1',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      id: 'msg1',
      ownerId: 'victim1',
      role: 'user',
      content: 'hello',
      language: 'en',
      mode: 'online',
      createdAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '6. Shadow field injection isAdmin on /users/user1',
    operation: 'create',
    path: '/users/user1',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      uid: 'user1',
      preferredLanguage: 'en',
      offlineModeEnabled: false,
      ttsEnabled: true,
      darkThemeEnabled: true,
      updatedAt: 'REQUEST_TIME',
      isAdmin: true,
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '7. Path ID poisoning with invalid characters',
    operation: 'create',
    path: '/users/user1/notes/bad$id!',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      id: 'bad$id!',
      ownerId: 'user1',
      title: 'Test',
      body: 'Note',
      createdAt: 'REQUEST_TIME',
      updatedAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '8. Client timestamp spoofing on message create',
    operation: 'create',
    path: '/users/user1/messages/msg2',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      id: 'msg2',
      ownerId: 'user1',
      role: 'user',
      content: 'hello',
      language: 'en',
      mode: 'online',
      createdAt: '2020-01-01T00:00:00Z',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '9. Immutable field mutation on note update (ownerId)',
    operation: 'update',
    path: '/users/user1/notes/note1',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      ownerId: 'user2',
      updatedAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '10. Invalid enum value for preferredLanguage',
    operation: 'create',
    path: '/users/user1',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      uid: 'user1',
      preferredLanguage: 'fr',
      offlineModeEnabled: false,
      ttsEnabled: true,
      darkThemeEnabled: true,
      updatedAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '11. Oversized string payload on message content (>16000 chars)',
    operation: 'create',
    path: '/users/user1/messages/msg3',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      id: 'msg3',
      ownerId: 'user1',
      role: 'user',
      content: 'A'.repeat(16001),
      language: 'en',
      mode: 'online',
      createdAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
  {
    name: '12. Wrong type on ttsEnabled update',
    operation: 'update',
    path: '/users/user1',
    auth: { uid: 'user1', email_verified: true },
    payload: {
      ttsEnabled: 'yes',
      updatedAt: 'REQUEST_TIME',
    },
    expected: 'PERMISSION_DENIED',
  },
];
