# Art direction

Every model in Keepwell is built in Blender from code (`tools/art/`). This page sets the rules
those scripts follow. `tools/art/build.py` checks the measurable ones and fails the build when a
model breaks them.

## The look

Cel shading with ink outlines. Each face takes one of three light bands from the game's sun
(lit, half, shade), and shade is a little cooler. A dark ink rim (#2b2230) runs round every shape:
0.03 wide on buildings, 0.018 on troops and raiders. The light is baked into the model's colours,
so models do not receive shadows; they still cast them on the ground.

Ink makes every edge visible. A part that the pixel pass used to hide now shows as a black
outline, so a model must hold up as a drawing. A small part gets a thinner rim, at most a third of
its smallest size, so eyes and buttons keep their colour. Glowing parts get no rim.

## The grid

One tile is one unit. A building covers a whole square of tiles: 1×1, 2×2, 3×3. The village is
32 tiles across, of which the blight leaves 20 to 24 open by Hearth level (the game draws the
edge as dense forest, `godot/forest.gd`), and campaign fields are 16, far more than the buildings
need, so buildings stand apart on open grass as in Clash of Clans. When the game picks a spot it
leaves a tile of grass round the new building.

- Every building and raider site stands on a **patch** of trodden ground, a shade darker than the
  grass and 0.02 high, that fills its footprint less 0.05 on each side. It shows where the tiles are
  without a raised slab, so two buildings side by side never merge into one paved block. The patch
  is lit like the ground and takes shadows. Farms, lumber camps and quarries have dug earth;
  raider sites have mud.
- Nothing but the patch reaches within 0.15 of the footprint edge: walls, roofs, eaves and props
  all stay inside, so a ring of grass shows round every building even when two touch. The main
  mass covers 55 to 70 % of the footprint.
- Raider sites and rubble drawn wider are narrowed to fit in the build; village buildings are drawn
  to fit and fail the check instead.
- Walls, posts and doors line up with the tile grid: edges at whole or half tiles where the size
  allows.
- The grass is one lit colour that `godot/grass.gdshader` breaks into soft patches of warmer and
  cooler green, with bands of light that roll across it in the wind. Low tufts of grass and flowers
  (`tuft_*`, `tools/art/terrain.py`), about one a tile, sway in the same wind. Their blades get no
  ink, and the game hides every tuft on a tile where something stands.

## Height

Buildings share one height scale, whatever their footprint. A bigger building is wider, never
taller. A building grows with its level, and only its highest level reaches the cap. The camera
looks down at 35°, so a building of height h hides about 1.4 h of ground behind it along the view,
about 1.5 tiles on each axis for a house at the cap.

The Hearth is the exception. It is a ring of hearth stones round a fire, and the fire is not part
of the model: the game draws the flame (`godot/fire.gd`), which rises over the cap and grows with
the level, 0.75 tiles at Spark and 0.4 more each level. The ring itself stays under 0.75 at every
level (`HEARTH_TOP` in `tools/art/build.py`) and its model marks where the flame stands with an
empty named `flame`. The flame is thin and stands in the middle of three tiles, so it hides less
than a house does.

| Line | Height |
|---|---|
| Cap for the main mass at the highest level | 1.6 |
| Each level below the highest | 0.2 lower: 1.4, then 1.2 |
| Thin accents (flag, finial, chimney top) | up to 0.3 over the level's cap |
| Wall top (eave) | about 0.6, 0.72, 0.82 for levels 1, 2, 3 |

A building with two levels caps at 1.4 and 1.6; one with a single level caps at 1.6. Raider sites
have no levels and use the full cap. A tower is as tall as a house of its level; it reads as a tower
by its narrow shape and its lookout, not by height.

## Shapes

- **Few, large shapes.** A building is a patch, one or two wall masses, a roof and three to six
  details that say what it is. Repeated small things (wheat, columns, stones) are the only reason to
  go past a few dozen parts.
- **No part thinner than twice the ink width:** 0.06 on buildings, 0.04 on a troop's limbs and
  weapons. A thinner part turns into a black line. Bowstrings, cords and reeds on troops are at
  least 0.02 across.
- **Flat walls.** A wall is one coloured mass. Stone shows as four to eight large quoins at the
  corners and a footing course, not as hundreds of separate stones. Plank and tile courses are
  two or three raised bands, not ten.
- **Thick roofs** with a clear overhang (0.12 to 0.15) and a ridge cap. One roof colour and its dark
  edge.
- **Chunky bevels:** 0.04 to 0.06 on main masses, so the cel bands catch a highlight on every edge.
- Doors face +z and windows +z or +x, the faces the camera sees.
- One glowing pane per window. Glow (windows, fire, kiln, crystals) is the only thing that is not
  cel-banded. The Hearth's flame is drawn like the app icon's: three nested tongues (outer, middle,
  core) with an ink outline, flat colours and no bands.

## Recognition

Each building kind owns one colour or shape that no other kind uses, so it reads at phone size.

| Building | Signature |
|---|---|
| Hearth | a fire on a ring of hearth stones, as on the app icon: rough stones at level 1, a wider double ring at 2, dressed stone with a gold band at 3, and at Flame (4) a still wider ring of granite three courses high with eight gold-capped posts and a moss banner, and at Blaze (5) four thinner courses in the same height, the fire on a two-step marble dais, taller posts with violet braziers, a marble gateway on the front corner and two banners; the flame grows and turns amber, gold, white, pale blue, then violet |
| House | warm thatch (level 1), red tile (levels 2 and 3) |
| Army camp | the cream pavilion with moss stripes, and the fire pit in a yard of trodden dirt |
| Farm | the gold wheat field |
| Lumber camp | stacked logs, cut ends pale |
| Quarry | grey cut blocks and the rock face |
| Library | the violet roof |
| Workshop | clay orange walls and the amber kiln |
| Tower | the slate-blue cap on a narrow shaft |
| Forge | the smoke-grey roof and the ember chimney |
| Watermill | the wheel and its blue water |
| Ember mortar | a round granite drum with a fat iron barrel aimed at the sky and embers glowing in its mouth |
| Outpost | a granite watch house with a round lookout under the tower's slate-blue cap, and moss banners; it stands only on the campaign field |
| Bell tower | the bronze bell in an open belfry under a shingle pyramid, beside a ringer's lodge |
| Training yard | the sand ring with straw dummies, in front of an open weapon shed |
| Scriptorium | the verdigris copper roof over tall lit windows, and a writing desk outside |
| Standing stone | a grey stone with pale teal glowing runes |
| Trader's cart | the ember-orange cloth cover and a glowing lantern; it has no patch, because it only visits |

**Levels** add height, material and trim, never footprint, and keep the signature colour. Level 1
is timber and thatch, level 2 adds a stone footing and more detail, level 3 dressed stone and gold
trim. Level 4 and up keep the level 3 shape and height and change material in bands of three
(docs/CONTENT.md). `build.py` makes them from the level 3 model with a swap table: in the stone band
(4 to 6) timber and plaster become stone and stone becomes blue-grey granite. Signature roofs and
caps keep their colour. Inside a band, banners count the level: one at 4, two at 5, three at 6.
Farms, lumber camps, quarries and the library draw their own level 4 before the swap: the farm's
granary and the lumber shed get slate roofs, and a log's cut end (`cutwood`) stays pale.

## The village and the raiders

The village is plumb and square: straight walls, level roofs, moss and gold cloth, amber glow.

Raider sites follow the same grid, height and thickness rules, in the rot palette: rot-purple
cloth and roofs, bog-green wood, fog grey. Their glow is blight magenta. Their shapes lean
5 to 10° and their roofs sag, so a raider camp reads as wrong next to the village.

## The campaign maps

Each campaign is one map seen from the south through a perspective camera (`tools/art/campaign.py`,
`ui/CampaignScene.kt`): lit land with hills, water and roads, cel woods, and one landmark per
place (`tools/art/landmarks.py`). A landmark is a single building whose shape says what the place
is: the Imp camp is one crooked imp house, the Ford tower one tower. Landmarks stand off the grid
and keep no footprint rule. A taken place flies a moss and gold banner on its building. A place
not yet open stays fully under cloud: no landmark, no name, no badge. The cloud takes its soft
bands from `godot/fog.gdshaderinc`, with no dither, and lifts away when the place opens.

The land takes its colours from a picture beside its model, `<map>_ground.png`, at eight texels a
unit. Its alpha holds the distance to the nearest road, and `godot/terrain.gdshader` cuts the roads
and their dark edges out of that distance, so they stay sharp at any zoom.

## Walls

A wall tile is a post at the tile's centre; link pieces join it to the posts on the next tiles in
+x and +z (`tools/art/walls.py`). Walls stay low, under 0.6, so they read as lines on the grass and
never hide a building. Level 1 is a timber palisade, level 2 stone with a dark coping, level 3
dressed stone with gold caps. Raider walls are leaning bog-wood stakes. The light is baked in, so
the x and z links are separate models.

## Troops and raiders

Troops are hearth constructs (clay, wicker, moss on stone) and glow amber. Raiders are rot and
fog and glow magenta. Their light bands follow height on the body (tops lit, undersides in shade),
because they turn while a building does not.
