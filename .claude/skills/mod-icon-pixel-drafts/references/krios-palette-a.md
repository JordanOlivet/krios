# Krios palette A (draft constants)

Source: icon draft script written this session. Confirm against the mod's current palette memory before reuse.

```python
EDGE, BASE, SHADOW, SCREEN = (58, 65, 78), (38, 43, 53), (23, 27, 34), (16, 20, 27)
BRIGHT, GLOW, DIM = (159, 240, 255), (49, 216, 255), (10, 110, 135)
ENERGY, AMBER, COPPER, COPPER_SH = (255, 176, 58), (232, 132, 59), (201, 117, 46), (122, 67, 28)
DEEP = (10, 13, 18)
```

- Cyan = software and KOIOS (GLOW for lit core, DIM for seams).
- Amber and copper = hardware (industry machines, grinding).
- Lessons from the first render: a near-black body reads as a void at 16 px, so lift the top face. A sparse starfield disappears, so use fewer, larger stars.
