# Composer design 05 — familiar text, photo and voice input

Status: explicitly approved by the user (“Approve this design”); implemented as a development checkpoint. Requested 4 November 2026. Supersedes separate input controls only after approval; retains existing theme palettes.

## Proposed layout

Rounded expanding composer anchored above keyboard/navigation insets:

    [attachment preview ×]  (only when attached)
    Message Simplify…
    [+]                       [mic] [voice / ↑]

+ opens a compact Camera / Photos / Files menu. The small dictation mic stays available while typing. The final control is voice mode while empty and Send when text/attachments are present. Text grows to a bounded height then scrolls. Back dismissing the keyboard leaves the complete composer usable. Small visible icons keep at least 48dp touch targets; no large competing submit buttons.

Selected attachment previews have remove controls and loading/error states. Photos remain temporary unless explicitly saved; attaching a progress photo does not silently change its local-only policy. Unsupported attachments must be rejected clearly. No implementation claim for files or vision inference yet.

Voice mode is a separate calm screen without chat history, using the separately approved agent appearance when available. No automatic recording when opening the page; clear recording/stop/cancel controls and accessible labels.

## Acceptance

Review actual preview with owner before UI implementation. Test empty/typing/attachment/sending/error, mic permission denied, cancelled selection, keyboard/back, rotation, dark/light palettes and large font. Verify text, dictation and audio interactions locally and on S24; request owner subjective feedback on reachability, spacing, clarity and comfort. Treat model vision support and successful interpretation separately from picker/composer rendering.

## Implementation checkpoint

Shared on Home and assistant text pages. Dictation is separate from voice mode and inserts a draft without auto-sending. Voice mode opens without recording. Attachment previews/removal use memory-only sessions, with opaque session IDs restored across configuration changes; process death drops image data. At most three images, 15-minute session expiry, normalized picker images up to 25 MB input/5 MB output. Camera currently uses the provider’s small returned preview; full-resolution capture is pending. Files is explicitly images-only; general documents are not supported. Image Send opens the existing photo review screen with the question, and Continue explicitly starts online analysis. This is not yet an inline multimodal conversation.

Build passed; 42 full emulator groups and 6 phone-safe S24 groups passed. Composer checks cover callback states, simulated dictation/cancellation, preview/removal and busy protection. These do not prove actual provider capture/recognition, rotation during in-flight decoding or live vision success. Owner hands-on check requested; subjective acceptance and expanded lifecycle/theme/font matrix remain open.
