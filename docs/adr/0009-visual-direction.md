# The visual direction is stage colour, quiet motion

> [Português](../pt/adr/0009-visual-direction.md)


**Status:** Accepted

## Context

The design brief fixed a calm, warm and tactile direction built on an indigo palette, the system font and Material 3 components. The design work then explored a different language: neon purple on black, Space Grotesk, a custom icon set, a 6 dp radius, 180 ms motion and full-purple screens for the detail and the confirmations. The maintainer chose the second direction.

Three forces constrain the choice. The product principles and anti-references in [`PRODUCT.md`](../../PRODUCT.md) do not change: the application must stay simple and must not look like a social feed or a gamified tracker. The palette must pass WCAG 2.2 AA at the measured pairs. The typeface must work offline, because the application promises to work without a network. Reversing the direction later touches every screen and every token.

## Decision

The visual language is the one in [`design-brief.md`](../design-brief.md): stage colour with quiet motion. The purple `#9146FF` carries the action and the stage screens; the layout, the typography and the movement stay quiet.

The palette, typography, spacing, radius, elevation, motion, icons and stage screens are defined in the design brief. The theme follows the system by default. Space Grotesk is bundled with the application under the SIL Open Font License 1.1, with its notice. The icon set is the Riffs set; Material Symbols is not a dependency.

The product principles and anti-references remain the test for every screen.

## Alternatives considered

- **Keep the documented calm and indigo direction, with the neon as an accent:** it contradicts the chosen screens, where the detail is a full purple stage; an accent cannot carry a screen.
- **A louder direction, with concert energy in motion and type:** it reopens the anti-references and the calm-motion principle, and turns attention away from the date.
- **Leave the direction open until implementation:** the documents would keep describing a direction the design no longer follows, and every implementer would choose differently.

## Consequences

- The design brief is rewritten; the old palette and the system-font rule are gone.
- Contrast is re-measured: white on the primary is 4.64:1, the tightest pair in the system, and the purple cannot be lightened without a new measurement.
- The font is bundled, and the licence notice travels with it.
- The icon set and the stage screens become documented components rather than design-file decisions.
- A future change to the palette or the typeface is a new ADR, not a tweak.
- The product principles and anti-references stay in force; the colour may be loud, the product may not.
