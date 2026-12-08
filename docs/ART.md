# Art direction

Every model in Keepwell is built in Blender from code (`tools/art/`). This page sets the rules
those scripts follow. `tools/art/build.py` checks the measurable ones and fails the build when a
model breaks them.

## Where the remake stands

Every model follows the direction described below.

- **Buildings**, at every level and in every variant, are drawn new from the parts under "The new
  direction" in `tools/art/parts.py`: `village.py` (Hearth, house, dew catcher, gold mine,
  watermill and the stores), `army.py`, `defence.py` (with the patrol post), `habits.py` (goal buildings and the
  trader's cart), `keepsakes.py`, `walls.py`, `traps.py` and `sites.py` (raider sites and rubble).
- **Map landmarks** (`landmarks.py`) keep their builders, so every banner stays where
  `CampaignMap.FLAGS` expects it. Their parts go through `landmarks.Mark`, which draws them in the
  direction's shapes.
- **Troops and raiders** (`units.py`) keep their builders, bones and clips. Their parts go
  through `body.Carved`, which cuts them in flat faces.
- **The villagers** (`villagers.py`) are drawn new as plain village folk, a man and a woman (see
  Villagers).
- **The Keeper** is drawn new as the first hero (`heroes.py`, see Heroes).
- **Trees**: the woods (`terrain.forest`), the map's trees (`campaign.map_tree`) and the trees
  baked into the two grounds (`terrain.tree`).
- **The lantern** (`buildings.lantern`), the app icon's lantern and the lamp by a habit's home,
  in the village's shapes, and the launcher icon rendered from it again (`tools/art/icon.py`).
- **The land of the campaign maps** in flat tones of the village's palette, and the cloud's puff
  as a heap of lumps (see The campaign maps).
- **Icons**: buildings, troops and the Keeper are rendered from their game models, spells from
  small emblems in `tools/art/spells.py` (see Ink).

`buildings.py` holds the older builders. Only the lantern, the flame mark and `PAD` are still used
from it. Before and after pictures of each family are in `docs/screenshots/art-direction/`.

## The look

Keepwell is a cosy, hand-made village at the edge of a forest, lit by lanterns and one fire. The
models are cel shaded with ink outlines. On a phone a house is smaller than a thumb, so a building
has to read by its outline and two or three colours.

**The roof comes first.** The camera looks down at 35°, so a roof is most of what the player sees
of a building. A building is a big roof in its role's colour on a low, broad wall, with one
glowing window. Everything else is small and few.

## One place

These hold for every village model, and they are what makes the buildings read as one village:

- One roof shape, the hat roof (below), in every size.
- One wall: pale daub with dark oak posts, standing broader at the foot than at the top.
- One stone: warm grey fieldstone, the same in the Hearth's ring, a house's footing and a chimney.
- One light: the same sun and the same three planes on every building.
- One glow: warm lamplight in every window, and the Hearth's fire in the middle.
- One ink colour (#2b2230), heavy round a building and light inside it.
- Colour that says something: the roof says what a building is for, and a glow says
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

Each role owns one roof colour, worn on the roof, or on the cap of a building without a roof. A
building keeps its roof colour at every level. The builders read the colours from one table,
`parts.ROOFS`, so moving a role to another colour is one line there and a rebuild.

| Role (`parts.ROOFS`) | Buildings | Roof |
|---|---|---|
| The Hearth | Hearth | hearth gold (#ecb748) on fieldstone; the only building with a fire and no roof |
| Homes (`home`) | house | madder red (`madder`, #c9573c) |
| Harvest (`harvest`) | dew catcher, gold mine, watermill | straw (`straw`, #dfb252), and the glow of what it makes: teal dew, gold ore |
| Stores (`store`) | dew basin, gold vault, ember chest | bark brown (`bark`, #8a6440), and the glow of what it holds: teal dew, gold, embers |
| Army and defence (`army`) | army camp, workshop, tower, ember mortar, air post, patrol post, outpost | slate blue (`slate`, #4f6c9a) |
| Craft and research (`craft`) | forge, stoneworks, lantern loft | soot grey (`soot`, #5b5557) |
| Goals and spirit (`goal`) | bell tower, training yard, scriptorium, standing stone, ember shrine | verdigris (`verdigris`, #5fa89a) |

- The lantern loft trains wisps, so it is not a store. It goes with craft: under slate its round
  tower would read as one more defence tower.
- The training yard is a goal building (the exercise goal), so it stays under verdigris with the
  other goal buildings.
- No roof is green. Green is the grass and the woods; on a roof it reads as foliage. Moss green
  (`moss`) stays on the village's banners and on the troops.
- `docs/screenshots/art-direction/roofs.png` shows every role in one view
  (`godot/dev/fixture_art_roofs.json`). Measured in that view as CIE Lab distances, the two
  closest roof tones are the shaded side of a straw roof and the lit side of a bark roof, 17
  apart; lit side against lit side, no two roles are closer than 28. No roof tone is closer than
  35 to the grass or to a crown.

Violet and magenta belong to the raiders and the blight. A village building does not wear them;
the Hearth's violet at Blaze is the one exception. The quarry and the library are no longer
kinds in the game (`Save.kt` turns them into a gold mine and a dew catcher). Their models stay in
the assets: the quarry under straw, the library under verdigris.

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
| 3 | 0.8 | the ground floor in dressed stone | three courses and a gold finial | one piece that is the building's own |
| 4 to 6 | as level 3 | every wall in stone, stone turns to granite | as level 3, in its signature colour | banners count the level |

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
  (docs/CONTENT.md). A kind's builder draws every one of its levels (`REMADE` in `build.py`): past
  level 3 it draws the level 3 shape and hangs one banner or pennant for each level past 3.
  `build.py` then swaps the materials (`STONE_BAND`): in the stone band (4 to 6) daub becomes
  field stone, and timber posts and field stone become blue-grey granite. Signature roofs and
  caps keep their colour, and a door's leaf (`plank`) and a log's cut end stay wood.
- A building with no wall to hang a banner on counts its levels another way: the Hearth with
  pennants on its ring, the gold mine with a banner on a pole, the standing stone by lighting
  the small stones at its foot.

## Ink

The ink is one colour, #2b2230, drawn as a hull round each part. Its weight says how much a part
matters (`ink=` on every part in `tools/art/kit.py`). The leaves of the woods' trees are the one
exception: they have no hull, and their shader draws their edge (see Trees).

| Weight | Width on a building | Used for |
|---|---|---|
| Full | 0.03 | masses: walls, roofs, stones, chimney stacks |
| Trim (`parts.INK_TRIM`) | 0.015 | parts that sit on or beside a mass: posts, door and window frames, steps, chimney caps, woodpiles, tubs |
| None (`parts.INK_NONE`) | no rim | strands, shutters, door leaves, bark bands, hoops, glow |

- Troops and raiders use 0.018 for the full weight. A hero's ink grows with the figure, to 0.0225
  (see Heroes).
- Map trees and the trees baked into the grounds use 0.6 and 0.8 of the full weight, because
  they stand in crowds.
- A small part gets a thinner rim, at most a third of its smallest size, so eyes and buttons keep
  their colour.
- Ink makes every edge visible, so a model must hold up as a drawing. Three small inked parts
  side by side read as a black smear at phone size: join them into one part or drop the ink.
- A building's icon is rendered from its model and inked again at the icon's own width
  (`tools/ui/building_icons.py`). Troop icons and the Keeper's are rendered the same way from their
  models, standing in the first frame of their Idle, and spell icons from the emblems of
  `tools/art/spells.py` (`tools/ui/unit_icons.py`). Every icon has a second render with twice the
  ink for 28 dp and under.
- The wicker archer and the wicker slinger share one body, so their icons are posed apart
  (`POSES` in `tools/ui/unit_icons.py`): the archer draws its bow, turned so the arc and the string
  face the camera, and the slinger holds its sling up over its head with the glowing stone hanging
  from the fist. The models carry the difference too: the bow is 0.4 long and bent 0.085 deep, and
  the sling's stone has a radius of 0.034. `docs/screenshots/art-direction/icons_archer_slinger.png`
  shows both before and after at 48, 32 and 24 dp.

## Light

The light is baked into the model's colours, so models do not receive shadows; they still cast
them on the ground. The sun stands to the left of the screen and a little toward the viewer, at
(-0.45, 1, 0.75).

Every model has three planes (`kit.PLANES`):

| Plane | Faces | Brightness | Lean |
|---|---|---|---|
| Lit | tops and the roof side toward the sun | 1.0 | warm |
| Half | the wall facing +z | 0.8 | none |
| Shade | the wall facing +x, undersides | 0.57 | toward the ink's violet |

The roof is always lighter than the walls and the two walls always differ, so a building reads as
a solid at any size.

Troops, raiders and villagers turn, so their planes follow height on the body: tops and what
faces up and forward are lit, sides are half, backs and undersides are in shade.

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
- **One mass of green.** The woods are a backdrop, so their greens stay close together and the
  buildings stand out against them. The oak (#4f9a35), the fir (#3c8840) and the birch (#6aa83b)
  differ by shape and trunk more than by colour: the fir is a little darker and cooler, the birch
  a little lighter. No crown is lime. Each tree leans only a touch warmer or cooler than its
  neighbours (`forest.gdshader`). In `forest.png` the woods' hues span 34° (99° to 133°, from
  the 5th to the 95th percentile of leaf pixels).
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
| Wall top (eave) | about 0.5, 0.66, 0.8 for levels 1, 2, 3 |

A building with two levels caps at 1.4 and 1.6; one with a single level caps at 1.6. Raider sites
have no levels and use the full cap. A tower is as tall as a house of its level; it reads as a tower
by its narrow shape and its lookout, not by height.

## Recognition

A role shares its roof colour, so each kind in it owns one shape that no other kind has. That
shape is what the player reads at phone size.

| Building | Signature |
|---|---|
| Hearth | a fire on a ring of hearth stones, as on the app icon: rough stones and two log benches at level 1, a wider double ring at 2, a dressed ring on a step with a thin gold coping and four gold-capped posts at 3, and at Flame (4) a still wider ring of granite three courses high with eight gold-capped posts and a moss banner, and at Blaze (5) four thinner courses in the same height, the fire on a two-step marble dais, taller posts with violet braziers, a marble gateway on the front corner and two banners; the flame grows and turns amber, gold, white, pale blue, then violet |
| House | the madder red hat roof over a lit gable window; the door is on the gable end |
| Army camp | a cream pavilion under a slate roof in the far corner of a yard of trodden dirt, with a camp fire, log seats and a spear rack |
| Dew catcher (`farm`) | a silk web strung from a thatched hood down to a stone basin of glowing teal dew |
| Gold mine (`lumber`) | a timbered mouth in a grey crag with seams of gold in the rock, rails out of the dark and a cart heaped with gold |
| Workshop (`barracks`) | the slate roof beside a clay kiln with an amber mouth, and clay pots |
| Stoneworks | the soot roof behind a timber hoist with a block of stone hanging from it |
| Lantern loft | a round daub tower under a soot cone with an open gallery of hanging lanterns |
| Ember shrine | an open verdigris canopy on four posts over a glowing ember bowl, on a stone floor |
| Forge | the soot roof with a stone chimney, an open glowing forge mouth and an anvil |
| Dew basin (`granary`) | a round bark-brown roof on posts over a tub of glowing teal dew |
| Gold vault (`timberyard`) | a low strongroom under bark brown with a round gold-bound door and ingots outside |
| Ember chest | a small bark-brown canopy on four posts over a chest |
| Tower | the slate-blue cone on a narrow shaft with lit slits |
| Air post | an open deck on timber legs with a great crossbow tilted at the sky, its bow painted slate blue |
| Patrol post | a guardhouse under slate beside a timber gate with a slate cap and a lantern hanging in it; a clay brute and a wicker archer walk round it (`core/Patrol.kt`) |
| Watermill | the wheel and its blue water |
| Ember mortar | a round stone drum with a slate rim and a fat iron barrel aimed at the sky, embers glowing in its mouth |
| Outpost | a stone watch house with a round lookout under the tower's slate-blue cap, and moss banners; it stands only on the campaign field |
| Bell tower | the bronze bell in an open belfry under a verdigris cap, on a slim tower beside a ringer's lodge |
| Training yard | the sand ring with straw dummies, in front of an open weapon shed under verdigris |
| Scriptorium | the verdigris roof over lit windows, and a writing desk outside |
| Standing stone | a grey stone with pale teal glowing runes |
| Keepsakes | a pale statue on a plinth, a stone fountain with blue water, an ember-orange banner on a pole, a timber arch on two stone piers |
| Trader's cart | the ember-orange cloth cover and a glowing lantern; it has no patch, because it only visits |

How a building changes with its level is under Levels above.

## The village and the raiders

The village stands broad and level: walls that narrow a little to the top, level ridges, moss and
gold cloth, warm lamplight.

Raider sites follow the same grid, height and thickness rules, in the rot palette: rot-purple
cloth and roofs, bog-green wood, fog grey. Their glow is blight magenta. Their shapes lean
5 to 10°, their walls spread toward the top where the village's narrow, and their roofs sag
along the ridge (`sites.sag_roof`), so a raider camp reads as wrong next to the village.

## The campaign maps

Each campaign is one map seen from the south through a perspective camera (`tools/art/campaign.py`,
`ui/CampaignScene.kt`): lit land with hills, water and roads, cel woods, and one landmark per
place (`tools/art/landmarks.py`). A landmark is a single building whose shape says what the place
is: the Imp camp is one crooked imp house, the Ford tower one tower. Landmarks stand off the grid
and keep no footprint rule. Their walls narrow to the top and their roofs are the village's hat
roof, or the raiders' sagging one under rot colours. The map's trees are a trunk under three
rough heaps, or three tiers for a pine, about 160 triangles each. A taken place flies a moss and gold banner on its building. A place
not yet open stays fully under cloud: no landmark, no name, no badge. The cloud is made of one
puff (`map_puff`), a heap of four round lumps, so a bank has the lumpy outline of the woods'
crowns. Faceted, the puffs read as ice. It takes its soft bands from `godot/fog.gdshaderinc`,
with no dither, and lifts away when the place opens.

The land is laid in flat tones with clean edges, as a model is cel shaded: three greens in
patches, close to the village's turf, then crag on the steep slopes and the heights, warm snow
on the peaks, and a rim of sand (reeds in the marsh) round the water. Only the haze over the far
end blends.

The land takes its colours from a picture beside its model, `<map>_ground.png`, at eight texels a
unit. Its alpha holds the distance to the nearest road, and `godot/terrain.gdshader` cuts the roads
and their dark edges out of that distance, so they stay sharp at any zoom.

## Walls

A wall tile is a post at the tile's centre; link pieces join it to the posts on the next tiles in
+x and +z (`tools/art/walls.py`). Walls stay low, under 0.6, so they read as lines on the grass and
never hide a building. Level 1 is a timber palisade, level 2 stone with a dark coping, level 3
dressed stone with gold caps, and level 4 the same in granite. Raider walls are leaning bog-wood stakes. The light is baked in, so
the x and z links are separate models.

## Troops and raiders

Troops are hearth constructs (clay, wicker, moss on stone) and glow amber. Raiders are rot and
fog and glow magenta. Their light planes follow height on the body (tops lit, undersides in
shade), because they turn while a building does not.

Every figure is cut in flat faces (`body.Carved`): a body mass is a box with one chamfer, a limb
or a pot is turned in six or eight sides, and a head or a boulder is a stone of twenty faces. A
figure is 1,000 to 1,900 triangles with its ink. Each part hangs rigidly on one bone, so the
shapes can change without touching the rig or the clips (Idle, Walk, Attack, and Sit for a
villager).

## Heroes

A hero is the figure a player notices first. The Keeper is the first, and more will follow; all
of them are built from the parts in `tools/art/heroes.py` and keep these rules.

- **Height.** A hero is a troop's body grown by `heroes.HERO_SCALE` (1.25). The top of the
  Keeper's hood stands at 1.02 tiles: 1.5 times a clay brute (0.67) and 1.4 times a wicker archer
  (0.72). The prop may stand higher; the Keeper's staff reaches 1.23. The size is in the model
  alone. Girth, reach and speed stay in `core/Village.kt`.
- **Silhouette.** Three things no troop has: a cloak with its hood up and a cape that reaches the
  calves (`heroes.hooded_cloak`), broad pauldrons (`heroes.pauldrons`) and one big prop held in a
  closed fist (`heroes.staff`). The outline must tell the hero from a troop with the colours
  taken away.
- **The cape moves.** It hangs on two bones, `cape` and `hem`: it sways at rest, trails and flaps
  twice a walk cycle, and flies up behind a strike. Its hem is a swallowtail.
- **The prop is one piece.** The shaft runs from the ground through the fist to the head, and
  the fist is part of the prop, so no pose pulls them apart. At rest the prop is planted and the
  hand reaches for it; on the march and in a strike it turns about the fist (`heroes.solve`).
- **One glow colour per hero**, on the prop's head, the eyes and one mark on the brow. The
  Keeper's is the Hearth's fire (`fire`, `amber`) in a hearth-gold cup. No two heroes share a
  glow, and none takes the raiders' magenta.
- **Gold.** A hero wears hearth gold (`hearthgold`) on the pauldrons, the clasp, the buckle and
  the prop. Troops wear none.
- **Cloth.** One strong cloth colour per hero, with its dark tone on the mantle and the hem. The
  Keeper's is ember (`embercloth`).
- **Ink.** The figure is grown with its ink, so a hero's outline is 0.0225 wide where a troop's
  is 0.018. No inked part is thinner than 0.045 once grown, twice the ink, as for every model.
- **Level.** A hero keeps its size and outline at every level. Its level shows as gold bands on
  the prop's shaft above the fist, one per gear rank (`rank=` of `heroes.staff`). The game draws
  one `keeper` model today, with no bands; a model per rank needs the game to ask for it.
- **Clips.** Idle, Walk and Attack, as for a troop, with the blow at 55% of the Attack. The Walk
  is timed for the grown stride, so the feet do not slide.

`docs/screenshots/art-direction/hero_keeper.png` shows the Keeper beside a clay brute and a
wicker archer, in the village and in a defence.

## Finds and animals

A find (`core/Wilds.kt`, `tools/art/wilds.py`) stands well inside its one tile and below half a
tile, so it never hides a building. Its glow says what it gives, as on the buildings: teal berries
for dew, gold lumps spilled from a log for gold, ember caps for embers, dark ore in a boulder for
iron, and a chest ajar on a gold glow for a little of each. Each is turned a little by its tile,
never so far that the log's cut end leaves the camera.

The hare and the robin have no bones or clips. The game moves and tips the whole model
(`Critters.pose`): a hop is a rise and a tilt, a rest is a peck or an ear twitch. They are cel
shaded upright like the troops and use the unit ink. The hare is a third of a tile long, the
robin a seventh, so both read beside a villager.

## Villagers

A villager is one of the owner's habits walking about the village (`core/Villagers.kt`). Villagers
are plain village folk, so the Keeper is the one figure on the grass that stands out.

- **Two bodies.** A man in a belted tunic over breeches and boots, with short hair and a beard,
  and a woman in a long dress with an apron, her hair in a bun. Which one a habit gets comes
  from its id (`Villagers.woman`), so it never changes; the woman's model is the man's name with
  `_f` (`Models.villager`).
- **Size.** The top of the man's head stands at 0.71 tiles, between a clay brute (0.67) and a
  wicker archer (0.72); the woman is drawn 0.95 of that. The Keeper's hood stands at 1.02.
- **No hero parts.** No hood, cape, pauldrons, staff or gold. Faces and hands are skin, not clay.
- **The goal's colour.** Each goal dresses both bodies in one colour with its dark tone on the
  shoulders and, for the woman, the skirt: sand for a habit without a goal, night blue for sleep,
  verdigris for exercise, purple for study. Each goal adds one mark: a nightcap, a headband, a
  book.
- **The lantern.** A small lantern of the Hearth's fire hangs from the right fist, a part of its
  own named `lantern`, which the game shows once the habit has been kept on enough days.
- **Clips.** Idle, Walk, Attack (a cheer) and Sit, with the lengths the game plays. Both bodies
  share one build, so the Walk keeps the stride it had.

`docs/screenshots/art-direction/villagers.png` shows the old villagers above the new ones.
