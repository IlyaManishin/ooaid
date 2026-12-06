# PR: Technical Specification 2 UI Refinements (`develop` -> `main`)

## Summary

Implemented all UI refinements from `docs/technical_specification_2.md`:

1. **Birth Date Picker (`BirthDatePickerDialog`)**
   - Switched year selector from 3 columns to a single vertical column with larger text (`18sp`).
   - Changed selected year and day highlight to soft green (`ui_switch_track_on` with `ui_green` text).
   - Added green stroke (`ui_green`) to the «Отмена» button.
   - Added smooth directional slide animations on month switch and left/right swipe gestures.
   - Changed top year header text color to black (`ui_text`).

2. **Hints & Confirmation Dialogs**
   - Softened placeholder hint color globally using `ui_hint` (`#9AA5B5`).
   - Added green stroke (`ui_green`) and single-line text to «Отмена» / «Не сохранять» buttons in all confirmation dialogs (`Ui.confirmDialog`).
   - Renamed unsaved exit buttons to «Не сохранять» and «Сохранить».
   - Added confirmation dialog before clearing birth date in the profile editor.

3. **Profile Photo Controls (`AccountFragment`)**
   - Added a fixed-height (`44dp`) control slot under the avatar: shows clickable «Нажмите на аватар для выбора фото» when empty, and two transparent circular icon buttons (delete in `ui_rose` on the left, crop `ic_ui_crop` in `ui_muted` on the right) when a photo is set.

4. **Gender Toggle & Profile Screen (`AccountFragment`)**
   - Unselected gender icon is now gray (`ui_muted`), with simultaneous smooth color transitions on toggle.
   - Removed direct editor navigation from avatar, sex, and age rows on the Profile screen and removed chevrons from sex and age rows.
   - Sex row icon on the Profile screen now dynamically reflects the selected gender (`ic_gender_male`, `ic_gender_female`, or `ic_gender_symbol`).

5. **Personal Record Dialog**
   - Updated trophy header icon and badge background to yellow (`ui_yellow_ink` on `ui_yellow_fill`).

## Verification Gate

- `./gradlew checkArchitecture :domain:test :infra:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — **BUILD SUCCESSFUL**.
- Manual verification on device/emulator: **Passed** (confirmed by project owner).
