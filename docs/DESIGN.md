# Design direction

This is a starting point. Step 21 of `PLAN.md` tests it with a prototype before it becomes final.

## Idea

**Home is the day as a timeline**, not a grid of cards. Work hours (09:00 to 18:30) are compressed. The study evening is expanded, because that is the part this dashboard helps with. The timeline is the one memorable element, so everything around it stays quiet.

```
Sunday, 27 December                 Streak: 6 days

09:00  Work                                 (compressed)
18:30
19:00  Full Cycle: Docker                   done
19:50  Break
20:00  Practice                         <-- now
20:50  Break
21:00  English
21:15  Anki
21:30
```

Content is left aligned. Times sit in their own column so they are easy to scan.

## Color (dark theme only)

| Name  | Hex       | Use             |
| ----- | --------- | --------------- |
| Night | `#17212B` | Page background |
| Dusk  | `#1F2C38` | Raised surfaces |
| Paper | `#E6E1D3` | Main text       |
| Fog   | `#93A1AD` | Secondary text  |
| Lamp  | `#E9B45B` | Only for "now"  |
| Sage  | `#8FBF9F` | Only for done   |

Never use color as the only signal: "now" and "done" also need text or an icon. Check text contrast against WCAG AA.

## Type

One family with clear weights, and tabular numbers so times line up. Choose the typeface during the prototype. Avoid all-caps labels and monospace used as decoration.

## Motion

- Two moments only: the "now" marker, and completing a block.
- Motion answers an action or shows a change. No entrance effects on every section.
- Respect `prefers-reduced-motion`.

## Writing

- Sentence case and simple verbs.
- Buttons say what happens: "Complete block", not "Submit".
- An empty screen says what to do next. An error says what failed and how to fix it.

## Quality floor

Works on a phone, has visible keyboard focus, and has loading, empty and error states.
