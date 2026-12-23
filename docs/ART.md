# Art direction

Every model in Keepwell is built in Blender from code (`tools/art/`). This page sets the rules
those scripts follow. `tools/art/build.py` checks the measurable ones and fails the build when a
model breaks them.

## The look

Keepwell is a small diorama made of soft clay: a cosy village in a clearing, lit by one sun, with
round trees and one fire in the middle. Everything looks as if a thumb had pressed it into shape.

- **Clay.** Every part is a lump with round edges and a matt surface. Nothing is a plain box.
- **No outlines.** Shapes are told apart by colour and by the soft shade where they meet.
- **Pastel.** Colours are warm and light. Shade turns to plum and never to black.
- **Chubby.** Parts are thicker and fewer than in life. A villager's head is a third of its height.
- **The roof comes first.** The camera looks down at 35°, so a roof is most of what the player sees
  of a building. A building is a big roof in its role's colour on a low, broad wall, with one
  glowing window. Everything else is small and few.

The pictures in `docs/screenshots/art-direction/` show the inked look before version 0.12. They are
kept as a record.

## Where things are

| Script | What it builds |
|---|---|
| `kit.py` | the palette, the shapes, rounding (`soften`) and the finish (`clay`) |
| `parts.py` | roofs, walls, doors, windows, chimneys and other pieces that buildings share |
| `village.py`, `army.py`, `defence.py`, `habits.py`, `keepsakes.py`, `walls.py`, `traps.py` | the village's buildings |
| `sites.py` | raider sites and rubble |
| `body.py`, `units.py`, `villagers.py`, `heroes.py` | figures, their bones and clips |
| `wilds.py`, `friends.py` | finds, the hare and the robin, and the ten animals of the gifts |
| `terrain.py` | the two grounds, tufts, flowers and the trees of the woods |
| `campaign.py`, `landmarks.py` | the campaign maps and the places on them |
| `emblems.py` | small models made only for icons: the spells, the fire jar, the flame |
| `lantern.py` | the lamp by a habit's home, and the outline of the flame |
| `store.py` | the launcher icon, the splash and the store art, from `docs/store/lantern.svg` |

## Clay

- **Round edges.** `kit.soften` rounds every edge that turns more than 34°, by 0.06 tiles or a
  third of the part's thickness, whichever is less. A part thinner than 0.024 is a flat patch or a
  strand and keeps its edges.
- **Smooth shading.** `kit.clay` smooths the normals over each part and weighs them by the size of
  the faces. Flat sides stay flat and the rounded edges carry the turn.
- **Contact shade.** `kit.clay` sends rays from every corner and bakes the shade into the vertex
  colours. A corner that sees no sky is multiplied by a warm plum (`CREVICE`). This is what makes a
  door sit in its wall and a house sit on its patch.
- **Light.** `godot/clay.gdshaderinc` lights the clay with one broad sun from the left and a soft
  sky. The light wraps far round a shape, and a faint sheen runs along the rim. The shader works
  this out itself, so a model costs the phone no light pass, and a figure that turns is always lit
  from the same side. The models still cast shadows on the ground.
- **Day and night.** `godot/daylight.gdshaderinc` tints everything by the hour. Night is a soft blue
  in which every shape stays readable.
- **Glow** (`kit.EMISSIVE`) is left out of the finish: lit windows, fire, dew, gold ore, runes and
  the raiders' blight.

## Shape language

- **The hat roof** (`parts.hat_roof`). One plump pillow of clay, round at the ridge and at every
  edge, with a fat ridge roll. From the eave to the ridge it is at least as tall as the wall under
  it.
- **Tapered walls.** A wall's top is 0.94 of its foot (`parts.TAPER`). Posts and chimneys narrow
  the same way.
- **Few and big.** A building is a patch, one wall mass, one roof and three to five details that
  say what it is: a door, one lit window, a chimney, a woodpile, a barrel. Most details are 0.2
  across or more. Small repeated things (flower boxes, door handles, rafters) are left out.
- **The gable end faces the camera.** A wall under the eave is hidden from above. The door and the
  lit window sit on the +x gable end, and the long wall stays plain or takes one more window.
- **No thin parts.** 0.06 or more on buildings, 0.04 on a troop's limbs and weapons. Bowstrings,
  cords and reeds are at least 0.02 across.
- **Stones and logs** are lumps with round corners, and no two stones in a ring are the same size.

## One place

These hold for every village model, so the buildings read as one village:

- One roof shape, the hat roof, in every size.
- One wall: pale daub with brown posts, broader at the foot than at the top.
- One stone: warm, light fieldstone in the Hearth's ring, a house's footing and a chimney.
- One glow: warm lamplight in every window, and the Hearth's fire in the middle.
- Colour that says something: the roof says what a building is for, and a glow says what it makes
  or holds (teal dew, gold, embers). Walls, timber and stone never carry a signature.

## Palette

`kit.PALETTE` holds every colour in the game. Names say what a thing is made of.

| Material | Name | Colour |
|---|---|---|
| Wall | `daub`, `daub_rose` for a variant | #fbe9d0, #f9d2c3 |
| Timber | `oak_dark` posts, `oak` logs and tubs, `oak_pale` cut ends and door frames | #a06f50, #c58f63, #ecd0a6 |
| Stone | `fieldstone`, `fieldstone_dark` | #dcd3c8, #bfb4a7 |
| Living rock | `crag`, `crag_dark` | #c6bbb2, #a89c92 |
| Granite, from level 4 | `granite`, `granite_dark` | #b9c3d6, #98a4bd |
| Lamp and window glow | `lamplight` | #ffd982 |

Each role owns one roof colour, worn on the roof, or on the cap of a building without a roof. A
building keeps its roof colour at every level. The builders read the colours from one table,
`parts.ROOFS`, so moving a role to another colour is one line there and a rebuild.

| Role (`parts.ROOFS`) | Buildings | Roof |
|---|---|---|
| The Hearth | Hearth | hearth gold (#ffcb5e) on fieldstone; the only building with a fire and no roof |
| Homes (`home`) | house | madder red (`madder`, #f1826b) |
| Harvest (`harvest`) | dew catcher, gold mine, watermill | straw (`straw`, #f8cb66), and the glow of what it makes: teal dew, gold ore |
| Stores (`store`) | dew basin, gold vault, ember chest | bark brown (`bark`, #c99167), and the glow of what it holds |
| Army and defence (`army`) | army camp, workshop, tower, ember mortar, air post, patrol post, outpost | slate blue (`slate`, #7f9fe3) |
| Craft and research (`craft`) | forge, stoneworks, lantern loft | soot mauve (`soot`, #948a9b) |
| Goals and spirit (`goal`) | bell tower, training yard, scriptorium, standing stone, ember shrine | verdigris (`verdigris`, #72ccb7) |

- The lantern loft trains wisps, so it is not a store. It goes with craft: under slate its round
  tower would read as one more defence tower.
- No roof is grass green. Green is the grass and the woods; on a roof it reads as foliage. Moss
  green (`moss`) stays on the village's banners and on the troops.
- Violet and pink glows belong to the raiders and the blight. A village building does not wear
  them; the Hearth's violet at Blaze is the one exception.
- The quarry and the library are no longer kinds in the game (`Save.kt` turns them into a gold mine
  and a dew catcher). Their models stay in the assets.

## Levels

A building grows with its level and keeps its shape and its signature, so a player sees the same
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
  (docs/CONTENT.md). A kind's builder draws every one of its levels (`KINDS` in `build.py`): past
  level 3 it draws the level 3 shape and hangs one banner or pennant for each level past 3.
  `build.py` then swaps the materials (`STONE_BAND`): in the stone band (4 to 6) daub becomes
  field stone, and timber posts and field stone become blue-grey granite. Signature roofs and
  caps keep their colour, and a door's leaf (`plank`) and a log's cut end stay wood.
- A building with no wall to hang a banner on counts its levels another way: the Hearth with
  pennants on its ring, the gold mine with a banner on a pole, the standing stone by lighting
  the small stones at its foot.

## Trees

The woods at the village edge are four models (`forest_oak`, `forest_fir`, `forest_birch`,
`forest_bush`) that the game sets out many times over (`godot/forest.gd`), each turned and sized at
random.

- An oak is one big ball of leaves on a stubby trunk with smaller balls pressed into its shoulders.
  A fir is three fat bells stacked on a short trunk. A birch is a tall egg of light leaves on a pale
  trunk with two dark bands. A bush is three low lumps.
- Balls are cut coarsely and shaded smooth. The woods fill most of the screen, so only the big lumps
  are cut finely.
- **One mass of green.** The greens stay close together, so the buildings stand out against them.
  Each tree leans a touch warmer or cooler than its neighbours, and a few stand in pink blossom
  (`forest.gdshader`). Trees deeper in are darker and cooler.
- The models carry no baked light, because the game turns each one. The shader lights them from the
  same sun as the buildings.
- The map's trees (`campaign.map_tree`) and the trees of the two grounds (`terrain.tree`) have the
  same shapes with fewer faces.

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
  (`tuft_*`, `tools/art/terrain.py`), about one a tile, sway in the same wind. The game hides every tuft on a tile where something stands.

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
cloth and roofs, bog-green wood, fog grey. Their glow is blight pink. Their shapes lean
5 to 10°, their walls spread toward the top where the village's narrow, and their roofs sag
along the ridge (`sites.sag_roof`), so a raider camp reads as wrong next to the village.

## The campaign maps

Each campaign is one map seen from the south through a perspective camera (`tools/art/campaign.py`,
`ui/CampaignScene.kt`): pastel land with hills, water and roads, clay woods, and one landmark per
place (`tools/art/landmarks.py`). A landmark is a single building whose shape says what the place
is: the Imp camp is one crooked imp house, the Ford tower one tower. Landmarks stand off the grid
and keep no footprint rule. Their roofs are the village's hat roof, or the raiders' sagging one
under rot colours. A taken place flies a moss and gold banner on its building.

A place not yet open stays under cloud: no landmark, no name, no badge. The cloud is made of one
puff (`map_puff`), a heap of round lumps, and lifts away when the place opens.

The land is laid in soft greens close to the village's grass, then rock on the steep slopes and
heights, warm snow on the peaks, and a rim of sand (reeds in the marsh) round the water. Its colours
come from a picture beside its model, `<map>_ground.png`, at eight texels a unit. The picture's
alpha holds the distance to the nearest road, and `godot/terrain.gdshader` cuts the roads out of that
distance, so they stay sharp at any zoom.

## Walls

A wall tile is a post at the tile's centre; link pieces join it to the posts on the next tiles in
+x and +z (`tools/art/walls.py`). Walls stay low, under 0.6, so they read as lines on the grass and
never hide a building. Level 1 is a timber palisade, level 2 stone with a dark coping, level 3
dressed stone with gold caps, and level 4 the same in granite. Raider walls are leaning bog-wood stakes. The
contact shade is baked in, so the x and z links are separate models.

## Troops and raiders

Troops are hearth constructs (clay, wicker, moss on stone) and glow amber. Raiders are rot and fog
and glow pink. They are round and a little clumsy, so they look mischievous and not cruel.

A figure has a big head, a short body and thick limbs, and every part is a ball, a roll or a turned
shape. Each part hangs rigidly on one bone, so the shapes can change without touching the rig or
the clips (Idle, Walk, Attack, and Sit for a villager).

## Heroes

A hero is the figure a player notices first. The Keeper is the first, and more will follow; all
of them are built from the parts in `tools/art/heroes.py` and keep these rules.

- **Height.** A hero is a troop's body grown by `heroes.HERO_SCALE` (1.25). The top of the
  Keeper's hood stands at 1.02 tiles: 1.4 times a clay brute (0.71) and 1.3 times a wicker archer
  (0.78). The prop may stand higher; the Keeper's staff reaches 1.23. The size is in the model
  alone. Girth, reach and speed stay in `core/Village.kt`.
- **Silhouette.** Three things no troop has: a cloak with its hood up and a cape that reaches the
  calves (`heroes.hooded_cloak`), broad pauldrons (`heroes.pauldrons`) and one big prop held in a
  closed fist (`heroes.staff`). The shape must tell the hero from a troop with the colours
  taken away.
- **The cape moves.** It hangs on two bones, `cape` and `hem`: it sways at rest, trails and flaps
  twice a walk cycle, and flies up behind a strike. Its hem is a swallowtail.
- **The prop is one piece.** The shaft runs from the ground through the fist to the head, and
  the fist is part of the prop, so no pose pulls them apart. At rest the prop is planted and the
  hand reaches for it; on the march and in a strike it turns about the fist (`heroes.solve`).
- **One glow colour per hero**, on the prop's head, the eyes and one mark on the brow. The
  Keeper's is the Hearth's fire (`fire`, `amber`) in a hearth-gold cup. No two heroes share a
  glow, and none takes the raiders' pink.
- **Gold.** A hero wears hearth gold (`hearthgold`) on the pauldrons, the clasp, the buckle and
  the prop. Troops wear none.
- **Cloth.** One strong cloth colour per hero, with its dark tone on the mantle and the hem. The
  Keeper's is ember (`embercloth`).
- **Level.** A hero keeps its size and shape at every level. Its level shows as gold bands on
  the prop's shaft above the fist, one per gear rank (`rank=` of `heroes.staff`). The game draws
  one `keeper` model today, with no bands; a model per rank needs the game to ask for it.
- **Clips.** Idle, Walk and Attack, as for a troop, with the blow at 55% of the Attack. The Walk
  is timed for the grown stride, so the feet do not slide.

## Finds and animals

A find (`core/Wilds.kt`, `tools/art/wilds.py`) stands well inside its one tile and below half a
tile, so it never hides a building. Its glow says what it gives, as on the buildings: teal berries
for dew, gold in a log for gold, ember caps for embers, dark ore in a boulder for iron, and a chest
ajar on a gold glow for a little of each. Each is turned a little by its tile, never so far that
the log's cut end leaves the camera.

The hare and the robin have no bones or clips. The game moves and tips the whole model
(`Critters.pose`): a hop is a rise and a tilt, a rest is a peck or an ear twitch.

Ten animals come with the gifts of full days (`core/Gifts.kt`, `tools/art/friends.py`): a hedgehog,
a duckling, a squirrel, a cat, a fox, an owl, a lamb, a badger, a fawn and a bear. Each is built
like a toy: a big round head on a small body, dark bead eyes and rosy cheeks. They are drawn at the
size of the hare and then grown by `GROW` (1.7), so the owner can tell them apart from the village's
usual camera. The gift screen and the album show them up close, so their balls are cut finely.

## Villagers

A villager is one of the owner's habits walking about the village (`core/Villagers.kt`). Villagers
are plain village folk, so the Keeper is the one figure on the grass that stands out.

- **Two bodies.** A man in a belted tunic over breeches and boots, with short hair and a beard,
  and a woman in a long dress with an apron, her hair in a bun. Which one a habit gets comes
  from its id (`Villagers.woman`), so it never changes; the woman's model is the man's name with
  `_f` (`Models.villager`).
- **Size.** The top of the man's head stands at 0.64 tiles, a little under a clay brute
  (0.71) and a wicker archer (0.78). The woman is drawn a touch smaller. The Keeper's hood stands
  at 1.02.
- **No hero parts.** No hood, cape, pauldrons, staff or gold. Faces and hands are skin,
  with dot eyes and pink cheeks.
- **The goal's colour.** Each goal dresses both bodies in one colour with its dark tone on the
  shoulders and, for the woman, the skirt: sand for a habit without a goal, night blue for sleep,
  verdigris for exercise, purple for study. Each goal adds one mark: a nightcap, a headband, a
  book.
- **The lantern.** A small lantern of the Hearth's fire hangs from the right fist, a part of its
  own named `lantern`, which the game shows once the habit has been kept on enough days.
- **Clips.** Idle, Walk, Attack (a cheer) and Sit, with the lengths the game plays. Both bodies
  share one build, so the Walk keeps the stride it had.

## Icons

Every icon of a building, troop, spell, trap or animal is a render of its own model in the game's own
clay light. `godot/dev/icons.gd` renders them and `tools/ui/icons3d.py` installs them (docs/UI.md,
Icons).
