# Changelog

## 1.0.1 (Wear OS and phone)

Battery
- Streaming replies redraw the screen at most about eight times a second instead of once per
  token; the final text is unchanged.
- The tile refreshes itself every two hours as a fallback; the app already pushes an update
  whenever its data changes.

Animations
- A pulsing "Claude is replying" bubble replaces the spinner while waiting for the first words.
- New messages fade and slide into place, and the reply bubble grows smoothly as it streams.
- The transcript follows new content with a smooth scroll, but only when you are already at the
  end, so it no longer pulls you away from an older message you scrolled back to.
- All looping and decorative motion is off when the system "Remove animations" setting is on.

Security
- Network security config on both apps: HTTPS only; release builds trust only system
  certificates (user-installed CAs are ignored).
- Chat threads on the watch are encrypted at rest with a non-exportable Android Keystore
  AES-256-GCM key (`cfw_data`), separate from the sign-in key. Existing chats are migrated on
  first launch and the plain copy is deleted only after the encrypted write succeeds.
- New Keystore keys prefer StrongBox hardware where the watch has it.
- Release builds strip verbose, debug and info logging.
- The adb provisioning receiver (debug and personal builds only) now requires
  `android.permission.DUMP`, which the adb shell holds and ordinary apps cannot, so other apps
  on the watch can no longer overwrite stored credentials.
- Phone app: the screen is excluded from screenshots and recents (FLAG_SECURE), and the
  clipboard is cleared after an API key is pasted.

## 1.0.0
- Release signing from CI secrets or a local keystore.properties, shared versioning, lint gate.
