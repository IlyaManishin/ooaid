# PR: TrackFit UI Changes (`develop` -> `main`)

## Summary

Implemented all UI and behavior refinements from `docs/TrackFit_UI_Changes.md`:

1. **Profile Screen & Calendar (`AccountFragment`, `BirthDatePickerDialog`)**
   - Reworked top profile card: solid white `ui_card` background, `ui_neutral` fill for Sex/Age/Coach rows, Age row aligned to avatar bottom, Sex/Age icons aligned with first letter of user name, Coach row raised with equal `12dp` top/bottom spacing.
   - Recolored bottom buttons: «Мои рекорды» (`ui_yellow_fill` / `ui_yellow_ink`) and «Редактировать профиль» (`ui_blue` / `ui_ocean`), keeping «Настройки» and `ui_border` strokes unchanged.
   - Swapped avatar controls (crop on left with `ui_neutral`, delete on right with `ui_pink`) and preserved `sourcePhoto` URI for re-cropping the original image.
   - Updated selected day and year background in `BirthDatePickerDialog` to `ui_mint`.

2. **Coach List & Detail Screen (`CoachFragment`)**
   - Moved «Выбран» badge inline to the right of the coach name in both list and detail views; aligned detail header text to the top of the avatar.
   - Added «Отказаться от тренера» button (`ui_pink` / `ui_rose`) when viewing the currently selected coach, disabling coach mode and returning to the list.

3. **Personal Records Screen & Modal (`AccountFragment`)**
   - Added fixed top-left yellow trophy badge, right chevron, and compact delete button centered vertically in record cards.
   - Made empty records placeholder a compact horizontal row with yellow trophy badge.
   - Styled «Добавить рекорд» button to match «Выбрать тренера» (`ui_text` / `ui_card`, no plus icon).
   - Updated record modal: starts with one empty parameter row on creation, pink delete button background, darker field captions (`ui_text`), saturated green «Сохранить» text, length limits (`40` / `20` / `20`), and discard confirmation on close when unsaved changes exist.

## Verification Gate

- `./gradlew checkArchitecture :domain:test :infra:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — **BUILD SUCCESSFUL**.
- Manual verification on device/emulator: **Passed** (confirmed by project owner).
