---
name: android-i18n-rtl
description: Internationalization (i18n) and RTL layout guardrails for this app's 17 values-* resource folders (including Arabic ar). Use when adding UI text, icons, layouts, or formatting in Compose or XML.
---

# Android i18n & RTL Guardrails

This app ships 14 filtered locales (`en`, `ar`, `de`, `es`, `fr`, `hi`, `it`, `ja`, `ko`, `pt`, `pt-rBR`, `ru`, `uk`, `zh-rCN`) across 17 `values-*` resource folders.

## Strings & Formatting
- Never hardcode user-visible UI text in Composables or Views; use `stringResource(R.string.*)` and add keys to `app/src/main/res/values/strings.xml`.
- Use `<plurals>` (`pluralStringResource`) for counts instead of manual `if (count == 1)` string concatenation.
- Use format placeholders (`%1$s`, `%2$d`) instead of string concatenation so word order stays translatable.
- Avoid putting untranslatable brand names or format tokens into translation strings without `translatable="false"` or `xliff:g`.

## RTL Layout Safety (`ar`)
- Always use logical start/end properties: `padding(start = ..., end = ...)`, `Alignment.CenterStart`/`CenterEnd`, `Arrangement.Start`/`End`.
- Never use physical `left`/`right` positioning for layout or text alignment unless intentionally direction-independent (e.g., video scrubbing timeline).
- Use `Icons.AutoMirrored.*` for directional icons (back arrows, forward chevrons, send, undo/redo) so they mirror automatically in RTL.
- Verify new screens or dense rows with an RTL preview (`@Preview(locale = "ar")`) or pseudolocale when layout alignment is non-trivial.
