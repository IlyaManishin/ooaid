# PR: Technical Specification UI & Record Date Updates (`develop` -> `main`)

## Summary

Implemented all requirements from `docs/technical_specification.md`:

1. **Profile Editor & Card**
   - Added gray hint «Ваше имя» to the profile name input field in `AccountFragment` (visible only when empty, never saved as value).
   - Updated default profile card title to «Имя не указано» when name is empty (`strings.xml`).

2. **Custom Birth Date Picker (`BirthDatePickerDialog`)**
   - Replaced system `DatePickerDialog` with a custom TrackFit-styled dialog (`calendar.png`), keeping the year on a separate top line above weekday/day/month, month & year switching, `maxDate = today` enforcement, and green «ОК» button with white text.

3. **Unified Confirmation Dialogs**
   - Updated `Ui.confirmExitDialog` and added `Ui.confirmDialog` styled after `dialog_box.png` for all unsaved-changes prompts as well as program deletion, profile photo deletion, and personal record deletion.

4. **Custom Auto-Start Time Picker (`AutoStartTimePickerDialog`)**
   - Replaced system `TimePickerDialog` with a custom TrackFit-styled dialog supporting both 24h analog clock dial (`wall_clock.png`) and manual keyboard input (`standard_hours.png`), preserving selected/entered time when switching modes.

5. **Avatar Crop Dialog (`AvatarCropDialog`)**
   - Centered the «Обрезка фотографии» title and updated the «Готово» button background to `ui_text` (matching «Сохранить» in the profile editor).

6. **Personal Record Dialog**
   - Replaced header icon with trophy badge matching the empty records state (`ic_ui_trophy`, `ui_green` on `ui_mint`).
   - Updated parameter delete icon color to `ui_rose` while keeping `ui_card` background.
   - Show «Параметры рекорда» heading only when all parameters are removed, shifting parameter groups cleanly without offset accumulation.
   - Added gray hints: «Ваше упражнение», and «Вес» / «100 кг» on the first existing parameter only.

7. **Personal Record Date Logic (`:domain`)**
   - Updated `AccountController.saveRecord` so that editing an existing record updates its date to `today()` only when exercise name or parameters actually change; no-op edits or reverted edits preserve the original date.
   - Updated `AccountControllerTest` and `MainActivitySmokeTest`.

## Verification Gate

Ran `./gradlew checkArchitecture :domain:test :infra:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — **BUILD SUCCESSFUL**.
Manual check on device/emulator: not performed (no emulator available in this environment).
