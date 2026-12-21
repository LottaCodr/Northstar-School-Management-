# Northstar design system

Researched from leading Figma Community / marketplace school-management dashboards and
rebuilt the UI to their shared standards. This document records the research and the
rules the stylesheet implements.

## Research sources

| Source | Where | Takeaways |
| --- | --- | --- |
| **School Management Admin Dashboard UI** — Eneh Mercy (Figma Community, 20.5k users, CC BY 4.0) | figma.com/community/file/1219642652767985298 | Canonical screen set for school admin: dashboard, students table, attendance, fees, notice board, calendar; organized global color/text styles |
| **Schoooli** school dashboard (Behance) | behance.net/gallery/185861803 | Violet primary on near-white cool gray; pastel-tinted stat cards; borderless cards ~16–20px radius; bold tabular KPI numerals; donut charts with rounded caps; sidebar active item = primary-tint pill |
| **SchoolHub** (Dribbble, Figma kit) | dribbble.com/tags/school-management | Pastel KPI cards (lavender/amber/sky), agenda side panel with time slots, white cards on #EEF3F8, hairline-free tables |
| **Educlass** education management UI kit | elements.envato.com | Deep-navy ink text, blue primary pill nav, icon chips in stat cards, published style guidelines (color + type variables) |
| **iStudent** / university dashboard concepts | uidux.com, uikitfree.com | Student-facing patterns: card hierarchy, schedule lists, avatar+name table cells |

Dark/neon outliers (e.g. lime-on-dark attendance concepts) were rejected: school staff
use these screens all day — light, calm, high-legibility is the genre standard.

## Adopted standards

### Layout
- Fixed 256px sidebar, white, hairline right border; logo + school switcher, grouped
  nav (section labels, 40px items, icon + label), user card pinned at bottom.
- Sticky 68px topbar: breadcrumb left; search pill, date, notifications, avatar right.
- Content max-width 1280px, 32/40px padding, 8pt spacing grid (4/8/12/16/24/32).

### Color
- Background: cool neutral `#F4F6FA`; cards pure white.
- Ink: deep navy `#17204A`; secondary `#5B6478`; faint `#97A0B4`.
- **One** primary: indigo `#5653C9` (tint `#EEF0FE`) for actions, active nav, links.
- Semantic: present/paid green, absent/overdue red, late/pending amber, info blue —
  always as *tinted pill + dot*, never raw saturated fills.
- Pastel avatar/icon chips (mint/lilac/peach/sky/rose) for categorical identity.

### Typography (Inter)
- Base 14px. Display 26px/800 for page titles, 15px/700 panel titles,
  28px/800 tabular KPI numerals, 11px/700 uppercase +0.08em table headers and section
  labels, 13px table cells. Nothing below 10.5px anywhere.

### Components
- Cards: 16px radius, hairline `#E8ECF3` border, soft shadow, 20–24px padding.
- Buttons: 40px primary (filled indigo, 10px radius), 34px outline ghost, text links in
  primary; icon + label; visible focus rings (3px primary tint).
- Tables: no vertical rules, hairline row separators, 52px rows, avatar+name primary
  cell, right-aligned icon actions, hover row tint, footer with counts.
- Status badges: rounded-full, tinted background, 5px dot, 11px semibold.
- Forms: 38px inputs, 10px radius, labels 11px semibold, indigo focus ring.
- Modals: 460px, 16px radius, blurred overlay, icon chip + title + subtitle header.
- Charts: rounded 4px bar caps, pastel series, dashed gridlines, donut center totals.
- Feedback: dark toast bottom-center with success check; amber demo-mode banner;
  centered empty states with icon, title, hint.

### Accessibility
- Contrast ≥ 4.5:1 for body text; status conveyed by icon/dot + text (not color alone);
  all interactive elements reachable and labeled (`aria-label` on icon buttons);
  visible focus states; touch targets ≥ 32px.

## Implementation

`src/style.css` is the single source of truth, organized as:
1. **Tokens** (`:root` custom properties: palette, type, spacing, radius, shadows)
2. Base/reset → layout shell → sidebar → topbar → page headers → cards/KPIs →
   dashboard panels → tables → badges → buttons/forms → modals/toast →
   module pages (portal, timetable, settings, login) → responsive breakpoints.

Component markup consumes the tokens through stable class hooks; page-specific one-off
styles are named utility classes (`.cell-strong`, `.modal-note`, …), never inline styles.
