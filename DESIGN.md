# Video Downloader — UI Design System

## Product mode
A task-first Android media downloader. The interface helps people capture one or more media URLs, inspect formats, queue transfers, manage files and adjust engine behavior. Bilibili and YouTube are supported sources, not the product's visual identity.

## Visual direction
Material 3 with a restrained technical-blue identity. The interface is calm, neutral and information-led. Source brands appear only in small source labels or account details; they never drive navigation, primary actions or page backgrounds.

## Tokens
- Primary: `#0061A4` (light), `#8FCBFF` (dark).
- Light surfaces: background `#F8F9FF`, surface `#FFFFFF`, variant `#E7ECF3`.
- Dark surfaces: background `#101418`, surface `#171C22`, variant `#2B333D`.
- OLED: true-black background `#000000`, raised surface `#070D13`.
- Bilibili pink `#FB7299`, Bilibili blue `#00AEEC`, YouTube red `#FF0033`: source markers only.
- Semantic green, amber and error tokens communicate task state, not decoration.

## Shape and spacing
Use the 4dp spacing rhythm, 16dp page gutters, 48dp minimum actions, 10–18dp component corners and 22–24dp shell corners. Keep one surface layer per task region; avoid card-in-card nesting and decorative shadows.

## Navigation
The persistent bottom navigation contains only Home and Downloads. Queue is a contextual section within Downloads. Settings is reached from the leading action on Home; secondary diagnostics and tools live under More tools in the Home overflow menu.

## Home
One compact, multiline, monospaced URL field supports long links and multiple pasted URLs. Parse is placed beside the field. Paste and text import are secondary actions. Clipboard detection, single-link preview, recent input and recent download content appear only when relevant.

## Downloads
Use one count source per view. Section tabs communicate active, queued, completed, failed and cancelled counts. Bulk actions are hidden when they have no eligible tasks. Search, sort, filters and task actions remain contextual.

## Interaction
Controls expose pressed, disabled, focus and loading states. Motion is reserved for layout changes and feedback, normally 150–250ms. Errors state what failed and how to recover. Empty states explain the next useful action.
