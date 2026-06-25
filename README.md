# Packaged MultiBlock

Packaged MultiBlock is a NeoForge 1.21.1 PackagedAuto addon for turning PackagedAuto multiblock-material packages into a dedicated PMB package item.

## What works

- Registers a PackagedAuto recipe type: `packagedmultiblock:multiblock`.
- The recipe type enables the normal PackagedAuto Encoder input slots plus output slots.
- The output slot is a display/dummy target, for example `immersiveengineering:cokebrick` for a Coke Oven.
- PackagedAuto still produces the intermediate `packagedauto:package` stack so AE2 can complete the crafting job using PackagedAuto's existing package output flow.
- The `MultiBlock Packager` is now a real block entity with a PackagedAuto-style screen.
- It exposes an item capability for input/output automation and an FE capability for RF/FE cables.
- Insert a PackagedAuto recipe holder or an encoded PackagedAuto package in the holder slot. The holder decides which PMB package is created.
- The 3x3 input grid accepts up to nine matching `packagedauto:package` stacks for the holder recipe; one package for each PackagedAuto pattern index becomes one `packagedmultiblock:package`.
- If its own holder slot is empty, the MultiBlock Packager also reads holder recipes from nearby PackagedAuto Packagers/Packager Extensions in a 3x3x3 area, matching PackagedAuto's extension-style recipe sharing.
- The MultiBlock Packager can draw FE from adjacent PackagedAuto Packagers/Packager Extensions before converting packages.
- When AE2 is loaded, the block exposes an AE2 in-world grid node, accepts SMART cable connections, charges from ME energy, and pushes completed PMB packages back into ME storage. It does not pull intermediate packages from ME storage by itself; packages must enter the placed MultiBlock Packager.
- Adjacent PackagedAuto Packagers/Packager Extensions try to eject valid multiblock `packagedauto:package` outputs into a neighboring MultiBlock Packager before sending them to Unpackagers or ME storage.
- AE Packaging Providers also route generated multiblock package outputs and PMB recipe requests into an adjacent MultiBlock Packager instead of advertising or completing the dummy output item.
- PMB package icons/names are derived from the encoded dummy output; the display stack is not stored on the package item so identical PMB packages share one stable AE item key.
- If the holder output maps to a known Immersive Engineering or Modular Machinery Reborn machine, the PMB package stores that structure id and right-click places it.
- If no matching placeable multiblock is found, the PMB package is still created as an item bundle; sneak-right-click unpacks the original recipe inputs.
- Put the intermediate `packagedauto:package` stacks in the input grid and take `packagedmultiblock:package` from the output slot.
- The PMB package stores the encoded display item stack and renders using that item stack's icon.
- Right-clicking the PMB package places the matching Immersive Engineering multiblock structure when the encoded inputs match a known IE multiblock.

## Example flow

1. In the PackagedAuto Encoder, select the `MultiBlock` recipe type.
2. Put the multiblock materials in input slots, for example 27 Coke Bricks.
3. Put the display/dummy result in the output slot, for example one Coke Brick.
4. Encode the pattern.
5. Use PackagedAuto packaging/provider flow with packaging enabled.
6. AE2 receives `packagedauto:package`, not raw Coke Brick.
7. Open the `MultiBlock Packager` screen.
8. Put the `packagedauto:package` in the input slot.
9. Take `packagedmultiblock:package` from the output slot; its icon is rendered from the encoded display item.
10. Right-click the PMB package to place the matching multiblock structure.

## Notes

- The user-facing shorthand `pmb:package` currently maps to the actual registered item id `packagedmultiblock:package` because the mod id is `packagedmultiblock`.
- The `MultiBlock Packager` screen is intentionally minimal: one input slot, one output slot, and the player inventory.
- Energy/progress/pattern-list behavior can be added later if it needs to mirror PackagedAuto's Packager fully.
