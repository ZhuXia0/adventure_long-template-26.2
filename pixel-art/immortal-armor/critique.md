# Immortal armor artwork checks

Brief: reference-inspired deep blue armor, gold shoulder piping, collar,
chest seal, belt, cuffs and boot tops. Native 64x32 humanoid UV textures,
separate inner leggings layer; four 32x32 item icons. Six shared colors,
upper-left light, opaque pixels and transparent empty areas.

Pass 1: Inspected outfit_preview.png and chestplate_preview.png. The four
armor regions and gold trim read clearly at native density. The open hood
preserves the player's face. Leggings and boots have distinct layers. The
tiny chest seal read as a filled blob and the mannequin lacked facial
landmarks needed to judge the hood opening. FIX: open up the seal centre,
add face/hair landmarks to the inspection mannequin only.

Pass 2: Inspected the regenerated front/back outfit, helmet and boots
previews. The hood is open, shoulders and belt align, both legs and both
arms are accounted for, boots cover only the lower shin, and gold piping
continues across adjacent arm UV faces. Palette remains six colors; item
stats report zero semi-alpha, isolated pixels or near-duplicate colors.
Native master textures and integer-scaled previews exported. SHIP.

Preview is a front/back UV inspection image, not an in-game screenshot.
