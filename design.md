# Subtle Skeuomorphic UI

> **Reference video:** [`docs/design-reference.mp4`](docs/design-reference.mp4) — the source UI demo this design language was derived from. Watch it to see the intended look and motion before applying these rules.

Use restrained gradients, highlights, shadows, and texture to suggest physical depth. Each effect should be barely noticeable on its own; removing it should make the interface feel flat.

## Surface
- Apply a subtle vertical gradient, slightly lighter at the top and darker at the bottom.
- Keep lighting direction consistent across panels and controls.

## Recessed Separators
- Use two tightly adjacent, thin lines: a dark 1px shadow followed by a light 1px highlight.
- Adjust thickness (for example, 0.5px–2px) to component size and display density; avoid making the lines look separate.

## Icons
- Use subtle top-dark, bottom-light shading to suggest a recessed surface.
- Keep the effect restrained, especially on small icons.

## Typography
- Engraved text: faint upper inner shadow and a subtle light shadow below.
- Raised text: reverse the lighting, with a highlight above and shadow below.
- Keep offsets and contrast minimal.

## Texture (Optional)
- Use an almost imperceptible horizontal texture.
- Keep it continuous across separators, as if the surface were textured before being divided into panels.

## Restraint
- Start around 1px and tune effects to component size, pixel density, and intended depth.
- Prefer low contrast and subtle opacity over obvious gradients or heavy shadows.
- Preserve a consistent lighting direction and material appearance.

## UI copy
- Visible UI must not contain instructional or descriptive behavior text (no hints, tips, or "点图片选择…" style sentences).
- Convey status with compact indicators only: the selected-count pill, the `待确认 N 项` chip, and highlighted workspace controls.
- Behavior documentation lives in `README.md` and `ARCHITECTURE.md`, not on screen.

**Guiding rule:** Light and depth should be perceptible without competing for attention.
