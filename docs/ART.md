# Art direction

Every model in Keepwell is built in Blender from code (`tools/art/`). This page sets the rules
those scripts follow. `tools/art/build.py` checks the measurable ones and fails the build when a
model breaks them.

## Where the remake stands

The models are being remade in one direction, described below. So far these follow it: the Hearth
at levels 1 and 3 (`hall_1`, `hall_3`), the house at levels 1 and 2, the dew catcher at levels 1
and 2 (`farm_1`, `farm_2`), the gold mine at levels 1 and 3 (`lumber_1`, `lumber_3`), and the
woods' trees (`forest_oak`, `forest_fir`, `forest_birch`, `forest_bush`). They are built in `tools/art/village.py` and `tools/art/terrain.py` from the parts
under "The new direction" in `tools/art/parts.py`. Every other model still has the older look:
thinner roofs, upright walls, the older light bands and one ink width. `build.py` lists the
remade buildings in `PILOTS`. Before and after pictures are in `docs/screenshots/art-direction/`.

## The look

Keepwell is a cosy, hand-made village at the edge of a forest, lit by lanterns and one fire. The
models are cel shaded with ink outlines. On a phone a house is smaller than a thumb, so a building
has to read by its outline and two or three colours.

**The roof comes first.** The camera looks down at 35°, so a roof is most of what the player sees
of a building. A building is a big roof in its family's colour on a low, broad wall, with one
glowing window. Everything else is small and few.

## One place

These hold for every village model, and they are what makes the buildings read as one village:

- One roof shape, the hat roof (below), in every size.
- One wall: pale daub with dark oak posts, standing broader at the foot than at the top.
- One stone: warm grey fieldstone, the same in the Hearth's ring, a house's footing and a chimney.
- One light: the same sun and the same three planes on every building.
- One glow: warm lamplight in every window, and the Hearth's fire in the middle.
- One ink colour (#2b2230), heavy round a building and light inside it.
- Colour that says something: the roof says which family a building belongs to, and a glow says
  what it makes or holds (teal dew, gold, embers). Walls, timber and stone never carry a
  signature.

## Shape language

- **The hat roof** (`parts.hat_roof`). A shallow skirt runs in from the eave, a steep crown stands
  on it, both ends are hipped back, and a fat ridge roll in the roof's dark colour closes the top.
  It is 0.08 to 0.09 thick at the eave and hangs 0.13 over the wall. From the eave to the ridge it
  is at least as tall as the wall under it: 0.64 over a 0.5 wall at level 1.
- **Tapered walls.** A wall's top is 0.94 of its foot (`parts.TAPER`), and posts and chimney
  stacks narrow the same way. Nothing in the village is a plain box.
- **Chunky.** A building is a patch, one wall mass, one roof and three to five details that say
  what it is: a door, one lit window, a chimney, a woodpile, a barrel. Most details are 0.2
  across or more. Small repeated things (flower boxes, door handles, rows of quoins, rafters) are
  left out.
- **The gable end faces the camera.** A wall under the eave is hidden from above: the camera sees
  it only up to the eave less the overhang. So the door and the lit window sit on the +x gable
  end, which runs up into the roof, and the long wall stays plain or takes one more window.
- **Soft edges, drawn by hand.** Main masses have one chamfer of 0.04 to 0.06 that catches the
  light. Stones are lumps with five or six sides, logs have six, and no two stones in a ring are
  the same size.
- **No part thinner than twice the ink width:** 0.06 on buildings, 0.04 on a troop's limbs and
  weapons. A thinner part turns into a black line. Strands that must be thin (a web, a cord) are
  drawn in colour with no ink. Bowstrings, cords and reeds on troops are at least 0.02 across.
- Round things (basins, rings, steps) are turned with 10 to 16 sides, and their stones are large
  blocks of two alternating tones.

## Palette

The village shares one set of materials, warm and a little greyed, so that roofs and glows are the
brightest things in it (`kit.PALETTE`, "The village palette of the new direction").

| Material | Name | Colour |
|---|---|---|
| Wall | `daub`, `daub_rose` for a variant | #f0dfba, #eccbb0 |
| Timber | `oak_dark` posts, `oak` logs and tubs, `oak_pale` cut ends and door frames | #5e3d27, #9c6b40, #cfa672 |
| Stone | `fieldstone`, `fieldstone_dark` | #bdb19c, #9a8f7c |
| Living rock | `crag`, `crag_dark` | #a39a8c, #84796c |
| Burnt wood and soot | `ash` | #4b403b |
| Window and lamp glow | `lamplight` | #ffcb66 |
| Ink | `ink` | #2b2230 |

Each family of buildings owns one signature colour, worn on the roof, or on the cap or cloth of a
building without a roof. A signature keeps its colour at every level. The first three rows are
built; the last three are the plan for the rest of the remake.

| Family | Buildings | Signature |
|---|---|---|
| The Hearth | Hearth | hearth gold (#ecb748) on fieldstone; the only building with a fire and no roof |
| Homes | house | madder red roof (#c9573c) |
| Harvest and stores | dew catcher, gold mine, watermill, dew basin, gold vault, ember chest | straw thatch (#dfb252), and the glow of what it makes or holds: teal dew, gold ore, embers |
| Army and magic | army camp, workshop, stoneworks, lantern loft, ember shrine, forge | moss green (#9cc43a) |
| Defence | tower, ember mortar, air post | slate blue (#4f6c9a) |
| Goals | bell tower, training yard, scriptorium, standing stone | verdigris (#5fa89a) |

Violet and magenta belong to the raiders and the blight. A remade village building does not wear
them; the Hearth's violet at Blaze is the one exception.

## Materials

- **Timber.** Dark oak posts 0.1 wide up the corners the camera sees. Logs are six-sided with
  pale cut ends turned to the camera. Timber is never a grid of thin beams across a wall.
- **Daub and plaster.** One flat, pale mass between the posts. No drawn cracks or patches. A
  variant of a building may use the rose daub.
- **Thatch.** The hat roof in straw, thick at the eave, one course at level 1 and one more course
  each level. No rods, ties or drawn straws.
- **Tile.** The same hat roof in madder red. Tiles are not drawn; the courses and the ridge roll
  are the only lines.
- **Stone.** Fieldstone in large pieces: lumps in a ring, blocks in a basin, one footing course
  under a wall. Dressed stone at level 3 is the same colour with straight sides and a darker cap.
- **Granite.** Blue-grey, and only from level 4 (the stone band, below).
- **Gold.** A thin rim or a cap, never a broad band: the Hearth's coping at level 3, post caps.
- **Glow.** One lit pane per window, with a dark frame. Glow is the only thing with no light
  planes. The Hearth's flame is drawn like the app icon's: three nested tongues (outer, middle,
  core) with an ink outline, flat colours and no bands.

## Levels

A building grows with its level and keeps its outline and its signature, so a player sees the same
building, bigger and better built.

| Level | Wall | Stone | Roof | Details |
|---|---|---|---|---|
| 1 | low, 0.5 to the eave | none; a daub chimney | one course | a woodpile, a clay pot |
| 2 | 0.66 | a fieldstone footing 0.2 high and a stone chimney | two courses | shutters, a second window, a barrel |
| 3 (plan) | 0.8 | the ground floor in dressed stone | three courses and a gold finial | one piece that is the building's own |
| 4 to 6 (plan) | as level 3 | every wall in stone, stone turns to granite | as level 3, in its signature colour | banners count the level |

- Levels add height, stone and trim, never footprint. Each level stands 0.2 higher (see Height).
- Stone climbs the wall: none, a footing, the ground floor, the whole wall.
- The roof never changes colour. Each level lays one more course on it.
- The Hearth has no roof, so its ring grows instead: rough stones round a fire bed with two log
  benches at level 1, a wider double ring at 2, a dressed ring on a step with a thin gold coping,
  four gold-capped posts and two stone seats at 3.
- The gold mine is a rock, so the rock grows instead of a wall: two beds of crag and a bare frame
  of two posts under a log lintel at level 1; three beds, a timbered porch on stone feet under a
  straw roof, more seams of gold, a bigger cart and cast ingots at 3. Its foot stays the same.
- Level 4 and up keep the level 3 shape and height and change material in bands of three
  (docs/CONTENT.md). `build.py` makes them from the level 3 model with a swap table: in the stone
  band (4 to 6) timber and plaster become stone and stone becomes blue-grey granite. Signature
  roofs and caps keep their colour. Inside a band, banners count the level: one at 4, two at 5,
  three at 6. Farms, lumber camps, quarries and the library draw their own level 4 before the
  swap: the farm's granary and the lumber shed get slate roofs, and a log's cut end (`cutwood`)
  stays pale.

## Ink

The ink is one colour, #2b2230, drawn as a hull round each part. Its weight says how much a part
matters (`ink=` on every part in `tools/art/kit.py`). The leaves of the woods' trees are the one
exception: they have no hull, and their shader draws their edge (see Trees).

| Weight | Width on a building | Used for |
|---|---|---|
| Full | 0.03 | masses: walls, roofs, stones, chimney stacks |
| Trim (`parts.INK_TRIM`) | 0.015 | parts that sit on or beside a mass: posts, door and window frames, steps, chimney caps, woodpiles, tubs |
| None (`parts.INK_NONE`) | no rim | strands, shutters, door leaves, bark bands, hoops, glow |

- Troops and raiders use 0.018 for the full weight.
- A small part gets a thinner rim, at most a third of its smallest size, so eyes and buttons keep
  their colour.
- Ink makes every edge visible, so a model must hold up as a drawing. Three small inked parts
  side by side read as a black smear at phone size: join them into one part or drop the ink.
- Older models have one weight for every part.

## Light

The light is baked into the model's colours, so models do not receive shadows; they still cast
them on the ground. The sun stands to the left of the screen and a little toward the viewer, at
(-0.45, 1, 0.75).

A building in the new direction has three planes (`kit.PLANES`):

| Plane | Faces | Brightness | Lean |
|---|---|---|---|
| Lit | tops and the roof side toward the sun | 1.0 | warm |
| Half | the wall facing +z | 0.8 | none |
| Shade | the wall facing +x, undersides | 0.57 | toward the ink's violet |

The roof is always lighter than the walls and the two walls always differ, so a building reads as
a solid at any size. Older models use three bands of 1.0, 0.78 and 0.6 with a cooler shade, which
puts the roof and the +z wall in the same band.

Troops and raiders turn, so their bands follow height on the body (tops lit, undersides in shade).

## Trees

The woods at the village edge are four models (`forest_oak`, `forest_fir`, `forest_birch`,
`forest_bush`, `tools/art/terrain.py`) that the game sets out many times over (`godot/forest.gd`),
each turned and sized at random.

- A crown is a few rough heaps of leaves, each a ball of six to eight sides; a fir is three
  tiers, each a cone on a short skirt. An oak is 200 triangles, a fir 140, a birch 150 and a
  bush 65, each fewer than the model it replaces. The meshes are built 1.3 times the size they
  show (`terrain.LEAF_GROW`), because the shader cuts their edge away.
- The models carry no baked light, because a turned tree would carry its light round with it.
  `godot/forest.gdshader` lights them from the same sun. Every heap carries the normals of a
  plain ball (`kit.round_normals`), so the light rounds it however few sides it has.
- Leaves are a picture, `forest_leaves.png`, which `terrain.leaves` writes beside the models: 384
  pixels square, tiling, with round clumps that overlap like scales, each made of leaves a third
  its size. A clump and each of its leaves is light at the upper left and dark at the lower
  right. The shader lays the picture over each tree flat to the screen and cuts the light into
  four flat tones. A clump's own light counts for more than the heap's, so the tones follow the
  clumps. Each clump shifts its tone a little. There are no dark lines between clumps.
- **The leafy edge.** Leaves have no ink hull. Toward a heap's rim the shader keeps only pixels
  that lie deep enough in a clump, and throws the rest away, so a crown's outline is its
  outermost clumps: round and lumpy, in one piece. The cut is complete a little inside the
  mesh's own edge, so no straight side of the mesh shows. A thin deep green line, the leaf's own
  colour darkened, runs just inside the outline and fades inwards. A fir's tier is cut the same
  way down its sides and along its skirt, whose normals turn down, so each tier is also shaded
  under its edge.
- A trunk keeps its ink hull and takes the sun's light in three tones. The picture shows only on
  leaves.
- The picture costs one texture read a pixel. Throwing pixels away costs the woods their early
  depth write on a phone. Without the hulls a crown has about half the triangles. The shadow
  pass neither reads the picture nor cuts: a crown's shadow is the whole heap.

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
| Wall top (eave) | about 0.5, 0.66, 0.8 for levels 1, 2, 3 (0.6, 0.72, 0.82 on older models) |

A building with two levels caps at 1.4 and 1.6; one with a single level caps at 1.6. Raider sites
have no levels and use the full cap. A tower is as tall as a house of its level; it reads as a tower
by its narrow shape and its lookout, not by height.

## Recognition

Each building kind owns one colour or shape that no other kind uses, so it reads at phone size.
A row for a building not yet remade describes its older model.

| Building | Signature |
|---|---|
| Hearth | a fire on a ring of hearth stones, as on the app icon: rough stones and two log benches at level 1, a wider double ring at 2, a dressed ring on a step with a thin gold coping and four gold-capped posts at 3, and at Flame (4) a still wider ring of granite three courses high with eight gold-capped posts and a moss banner, and at Blaze (5) four thinner courses in the same height, the fire on a two-step marble dais, taller posts with violet braziers, a marble gateway on the front corner and two banners; the flame grows and turns amber, gold, white, pale blue, then violet |
| House | the madder red hat roof over a lit gable window; the door is on the gable end |
| Army camp | the cream pavilion with moss stripes, and the fire pit in a yard of trodden dirt |
| Dew catcher (`farm`) | a silk web strung from a thatched hood down to a stone basin of glowing teal dew |
| Gold mine (`lumber`) | a timbered mouth in a grey crag with seams of gold in the rock, rails out of the dark and a cart heaped with gold |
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

How a building changes with its level is under Levels above.

## The village and the raiders

The village stands broad and level: walls that narrow a little to the top, level ridges, moss and
gold cloth, warm lamplight.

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
