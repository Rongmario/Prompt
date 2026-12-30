# Changelog

## 0.4.1 - 2026-12-30

### Testing

- Wait for the wall before clicking the carried lever *[commit by [@Rongmario](https://github.com/Rongmario) in [e2275a3](https://github.com/Rongmario/Prompt/commit/e2275a37d55c4105893c60cfa43e1048b009aaaf)]*

**Full Changelog**: https://github.com/Rongmario/Prompt/compare/0.4.0...0.4.1

## 0.4.0 - 2026-12-30

> [!WARNING]
> This version has breaking changes! More details below.

### Breaking Changes

- Stop allocating poses, item matrices and unmoved parts every frame *[commit by [@Rongmario](https://github.com/Rongmario) in [5904f3e](https://github.com/Rongmario/Prompt/commit/5904f3ec18dfaf87d92e4c1bccbfca375a50137b)]*
  - A PoseStack.Pose kept past its popPose() is now overwritten by the next push.
- Draw contraptions, kinetics, items and curved track on the GPU *[commit by [@Rongmario](https://github.com/Rongmario) in [839865a](https://github.com/Rongmario/Prompt/commit/839865aaa8047a1e566b91e875d29c9c1c1082f3)]*
  - ContraptionEntityRenderer.applyLocalTransforms() is now public, and InstancedModels.Part has a new item component.

**Full Changelog**: https://github.com/Rongmario/Prompt/compare/0.3.0...0.4.0

## 0.3.0 - 2026-12-29

> [!WARNING]
> This version has breaking changes! More details below.

### Breaking Changes

- Let basin recipes use fluid already in the output tanks *[commit by [@Rongmario](https://github.com/Rongmario) in [5fd5b53](https://github.com/Rongmario/Prompt/commit/5fd5b53d6a9f9b45d178ee9ef59afce39d58c4ff)]*
  - BasinBlockEntity.getInputFluidTanks() is now getRecipeFluidTanks().
- Turn the display board's flaps *[commit by [@Rongmario](https://github.com/Rongmario) in [812749f](https://github.com/Rongmario/Prompt/commit/812749f9821d68007b31b15fca9304196aabfe33)]*
  - Text on display boards placed before this is not carried over, boards now need medium speed, and rows join only where they are the same length.

### Comprehensive

- Finish the train screens *[commit by [@Rongmario](https://github.com/Rongmario) in [a09836a](https://github.com/Rongmario/Prompt/commit/a09836a6f2d5b0073f9a0a5a92caaf1aa6bbd868)]*

### Feature

- Make redstone, glowstone and gunpowder from potions in a spout *[commit by [@Rongmario](https://github.com/Rongmario) in [11aa22d](https://github.com/Rongmario/Prompt/commit/11aa22d97487170566a953fb052603576480e4e2)]*
- Connect the textures of what a copycat wears *[commit by [@Rongmario](https://github.com/Rongmario) in [440afed](https://github.com/Rongmario/Prompt/commit/440afede5adfe0c570b23011921609bdc405daae)]*
- Edit schedules on Create's card screen *[commit by [@Rongmario](https://github.com/Rongmario) in [a09836a](https://github.com/Rongmario/Prompt/commit/a09836a6f2d5b0073f9a0a5a92caaf1aa6bbd868)]*
- Outline where a moved train will stand, on curves too *[commit by [@Rongmario](https://github.com/Rongmario) in [a09836a](https://github.com/Rongmario/Prompt/commit/a09836a6f2d5b0073f9a0a5a92caaf1aa6bbd868)]*
- Move the levers of train controls while someone drives *[commit by [@Rongmario](https://github.com/Rongmario) in [a09836a](https://github.com/Rongmario/Prompt/commit/a09836a6f2d5b0073f9a0a5a92caaf1aa6bbd868)]*
- Mark the bogey places on a station's assembly track *[commit by [@Rongmario](https://github.com/Rongmario) in [a09836a](https://github.com/Rongmario/Prompt/commit/a09836a6f2d5b0073f9a0a5a92caaf1aa6bbd868)]*
- Add a config screen behind a Prompt menu button *[commit by [@Rongmario](https://github.com/Rongmario) in [96305b9](https://github.com/Rongmario/Prompt/commit/96305b916d6b8a4d2d773c7fb950f6b466e58d93)]*
- Lean the track block where two slopes meet *[commit by [@Rongmario](https://github.com/Rongmario) in [4803019](https://github.com/Rongmario/Prompt/commit/4803019306c59082725fb59e6a0fe2c6a50cb239)]*
- Outline track with Create's shapes *[commit by [@Rongmario](https://github.com/Rongmario) in [4ffa153](https://github.com/Rongmario/Prompt/commit/4ffa1538b1dcb53844ef4e23bd068d9a320df326)]*
- Let a bogey hang under its track *[commit by [@Rongmario](https://github.com/Rongmario) in [7a27bed](https://github.com/Rongmario/Prompt/commit/7a27beda74e68aaa84383a9257087bdf77f69319)]*
- Give each run of track a material that bogeys are built for *[commit by [@Rongmario](https://github.com/Rongmario) in [73955ed](https://github.com/Rongmario/Prompt/commit/73955edb8f740855a920db7ed4cbab4264484238)]*
- Draw signal markers and light their lamps *[commit by [@Rongmario](https://github.com/Rongmario) in [5fe9736](https://github.com/Rongmario/Prompt/commit/5fe9736bc508ae169b5084752fa95c593163c5b5)]*
- Draw the girders under curved track *[commit by [@Rongmario](https://github.com/Rongmario) in [6c6ee86](https://github.com/Rongmario/Prompt/commit/6c6ee86923e5fccf1ec14c1666e6167306f424f7)]*
- Crack every cell of a belt, curve or water wheel being broken *[commit by [@Rongmario](https://github.com/Rongmario) in [77ade1a](https://github.com/Rongmario/Prompt/commit/77ade1ae5ebb5ab4d9fadf8016823b7966a2fbac)]*

### Bug Fix

- Keep water from spilling off the side of a water wheel *[commit by [@Rongmario](https://github.com/Rongmario) in [3b824e1](https://github.com/Rongmario/Prompt/commit/3b824e189dd84c8f301477ca97f3964100bbae6d)]*
- Let fans blow through empty copycats *[commit by [@Rongmario](https://github.com/Rongmario) in [25329f2](https://github.com/Rongmario/Prompt/commit/25329f2a1cc7aaefe8702fa79ba3234325f61c36)]*
- Point mechanical crafter arrows the right way *[commit by [@Rongmario](https://github.com/Rongmario) in [6407b16](https://github.com/Rongmario/Prompt/commit/6407b1689f0e2f5a2f13238d17406a91174b2c4e)]*
- Hurt what a moving train runs over *[commit by [@Rongmario](https://github.com/Rongmario) in [120f334](https://github.com/Rongmario/Prompt/commit/120f334fd9810c0c0704427cfbcef4181d352c61)]*
- Burn vanilla fuel in trains *[commit by [@Rongmario](https://github.com/Rongmario) in [41adca4](https://github.com/Rongmario/Prompt/commit/41adca4a149e254d1132f3d7a412191b35c88d93)]*
- Settle light before drawing instances, for Alfheim *[commit by [@Rongmario](https://github.com/Rongmario) in [e11782b](https://github.com/Rongmario/Prompt/commit/e11782b815269f3ea44d5b08a587bedd34efe8d4)]*
- Work actors on a bearing's axis and hold contraption actors on pistons *[commit by [@Rongmario](https://github.com/Rongmario) in [89784dc](https://github.com/Rongmario/Prompt/commit/89784dc638a4b065b7b92fab0b7cff2781cd745e)]*
- Sort the translucent faces of contraptions *[commit by [@Rongmario](https://github.com/Rongmario) in [bcb27f8](https://github.com/Rongmario/Prompt/commit/bcb27f86e2abe6591e9d4312b895ca8874c0706c)]*

### Performance

- Instance belts and scrolling textures *[commit by [@Rongmario](https://github.com/Rongmario) in [3b612de](https://github.com/Rongmario/Prompt/commit/3b612deeb7f7d6b58d4fe223751ed18dd6787599)]*

### Documentation

- Say what is instanced *[commit by [@Rongmario](https://github.com/Rongmario) in [655a91a](https://github.com/Rongmario/Prompt/commit/655a91a538850263ed8907b141ceb7213119264a)]*

### Testing

- Check train fuel, observer filters, run-overs and station offsets *[commit by [@Rongmario](https://github.com/Rongmario) in [8d4a53b](https://github.com/Rongmario/Prompt/commit/8d4a53b331aaa2bb222bf16732b02c27777be94e)]*
- Run Create's game tests against Prompt *[commit by [@Rongmario](https://github.com/Rongmario) in [768cfdc](https://github.com/Rongmario/Prompt/commit/768cfdc6290b4c07e668a30bb1ee5587a4a42fa6)]*

**Full Changelog**: https://github.com/Rongmario/Prompt/compare/0.2.0...0.3.0

## 0.2.0 - 2026-12-29

> [!WARNING]
> This version has breaking changes! More details below.

### Breaking Changes

- Give the legacy materials Create's behaviour *[commit by [@Rongmario](https://github.com/Rongmario) in [82870e8](https://github.com/Rongmario/Prompt/commit/82870e872d91bb2a55a978770c7ed48006ecd91e)]*
  - Chromatic compound no longer turns into refined radiance just by lying in light.
- Give girders, scaffolding and metal ladders Create's behaviour *[commit by [@Rongmario](https://github.com/Rongmario) in [484191d](https://github.com/Rongmario/Prompt/commit/484191dc1f3f6ea64543acba6d760d170514aa93)]*
  - Girders already placed side by side stand as separate poles until set again.
- Hang blueprints in three sizes with a recipe screen for each section *[commit by [@Rongmario](https://github.com/Rongmario) in [257d53a](https://github.com/Rongmario/Prompt/commit/257d53acedb358a0777ebb25fbdaf0b57b253a58)]*
  - Recipes on blueprints hung before this are dropped, and sneaking no longer writes a held item into the recipe.
- Give the worldshaper its brushes, tools, placement and patterns *[commit by [@Rongmario](https://github.com/Rongmario) in [ca1784e](https://github.com/Rongmario/Prompt/commit/ca1784ef9e1e94c50203dde0bf3854e01c4adc76)]*
  - A configured worldshaper's saved size is dropped and it starts at three wide.
- Finish the linked controller and put it on the lectern *[commit by [@Rongmario](https://github.com/Rongmario) in [ec5175c](https://github.com/Rongmario/Prompt/commit/ec5175c3af5ccc36dfcbc4fd98bb58a080973d66)]*
  - Clicking a link no longer copies its frequencies into the next free key, and sneaking no longer clears the controller.
- Finish the display links *[commit by [@Rongmario](https://github.com/Rongmario) in [9905f5d](https://github.com/Rongmario/Prompt/commit/9905f5d2def3538439f2a67f356049cb2dfdbb31)]*
  - Links no longer look along their facing for a target, so links already placed have to be pointed again. Time of day now needs a cuckoo clock, and fill level is measured over the threshold switch's own range.
- Give each potato cannon ammunition its own behaviour *[commit by [@Rongmario](https://github.com/Rongmario) in [13e8b68](https://github.com/Rongmario/Prompt/commit/13e8b68a5aaaebdf4ab253e1591596c628fc9510)]*
  - Damage, reload and knockback follow Create, and a shot is no longer recovered without Potato Recovery.
- Finish the redstone blocks' settings *[commit by [@Rongmario](https://github.com/Rongmario) in [bd0a7ba](https://github.com/Rongmario/Prompt/commit/bd0a7ba929b4c7bc6ee481a3340fb8a386a397b1)]*
  - Placed content observers and threshold switches load with a new orientation. A switch watching a tank counts millibuckets, and on a rope pulley it reads the height of the rope's end.
- Hand schedules to the conductor *[commit by [@Rongmario](https://github.com/Rongmario) in [809fe66](https://github.com/Rongmario/Prompt/commit/809fe669d9475c512261b604b82609eedec7d9b4)]*
  - Clicking any part of a carriage no longer takes or returns a schedule.
- Run a station from a screen *[commit by [@Rongmario](https://github.com/Rongmario) in [e255a71](https://github.com/Rongmario/Prompt/commit/e255a71c227c5eed0cb3ed71f70733ff979d36d2)]*
  - Clicking a station no longer assembles or disassembles on its own.
- Add the other schedule instructions and wait conditions *[commit by [@Rongmario](https://github.com/Rongmario) in [cb93a70](https://github.com/Rongmario/Prompt/commit/cb93a70a8b77403c41bc70cc8ac607926f5711d3)]*
  - ScheduleEntry.conditions is now ScheduleEntry.columns.
- Require train controls and a driver *[commit by [@Rongmario](https://github.com/Rongmario) in [5411d24](https://github.com/Rongmario/Prompt/commit/5411d24e69fa17275770326f0f0d0749f6140d56)]*
  - Trains need Train Controls to assemble and a driver to follow a schedule.
- Pick the track spot with stations, signals and observers *[commit by [@Rongmario](https://github.com/Rongmario) in [6637cc3](https://github.com/Rongmario/Prompt/commit/6637cc32ca85ac817be30320631106664c496f99)]*
  - The items no longer place without a picked spot.
- Lay track between two clicks, with curves and slopes *[commit by [@Rongmario](https://github.com/Rongmario) in [51f2f92](https://github.com/Rongmario/Prompt/commit/51f2f92a9ae96b18d82945c1dfc67e6451ef9f9c)]*
  - Clicking track with track no longer crosses it. Lay a run across the line to make a crossing.
- Port table cloth displays and shops *[commit by [@Rongmario](https://github.com/Rongmario) in [e151690](https://github.com/Rongmario/Prompt/commit/e151690d7db80efdfbe97c623032ecbd74e471a9)]*
  - Table cloths now have a block entity, and shopping lists stack to one.
- Port stock keeper categories and the network lock *[commit by [@Rongmario](https://github.com/Rongmario) in [ae4472c](https://github.com/Rongmario/Prompt/commit/ae4472c10eabae70855c046100353512ce4e5b2a)]*
  - An empty hand on a manned stock ticker no longer reads out the stock. Sneak to read it.
- Port stock link tuning feedback and request effects *[commit by [@Rongmario](https://github.com/Rongmario) in [d254ff5](https://github.com/Rongmario/Prompt/commit/d254ff5537f9b2434eeeb8d95d3cf3535ab8f8dd)]*
  - The stock ticker, redstone requester and gauges no longer hand their frequency to anyone on a locked network.
- Port package damage, breaking and chute intake *[commit by [@Rongmario](https://github.com/Rongmario) in [ad30103](https://github.com/Rongmario/Prompt/commit/ad30103dddb2fe3fabcf1a121541780ab760d3c6)]*
  - Fire, water and /kill no longer treat a package like any other hit.
- Deliver postbox mail by train *[commit by [@Rongmario](https://github.com/Rongmario) in [08b85bd](https://github.com/Rongmario/Prompt/commit/08b85bdf7f60ecf750af46297a9410584a6ead70)]*
  - Postboxes now ask for a station when placed.
- Port the package port screen and postbox flag *[commit by [@Rongmario](https://github.com/Rongmario) in [5096b9d](https://github.com/Rongmario/Prompt/commit/5096b9d376d0832090ad10048e6b8824c45c5542)]*
  - A name tag no longer sets a port address and a click no longer hands out a package. A postbox is open only while viewed.
- Port chain conveyor routing, port targeting and the frogport *[commit by [@Rongmario](https://github.com/Rongmario) in [b973780](https://github.com/Rongmario/Prompt/commit/b973780d97c6f6d99ecbd131f10016ab7213025b)]*
  - Chains are strung with prompt:chain, one per 2.5 blocks, instead of a lead. Packages riding a chain in an old world are lost. A frogport serves only the inventory below it and the wrench no longer turns it. A chain conveyor no longer pushes into neighbouring inventories.
- Port factory gauge connections and screens *[commit by [@Rongmario](https://github.com/Rongmario) in [a9c91ec](https://github.com/Rongmario/Prompt/commit/a9c91ec3805aa69086c0b2d53ec4261258f35499)]*
  - Clicking a gauge panel now opens its screen, and sneaking with empty hands no longer clears its item.
- Port stock keeper, redstone requester and factory gauge panels *[commit by [@Rongmario](https://github.com/Rongmario) in [a120185](https://github.com/Rongmario/Prompt/commit/a120185ad7499071c8e5d3fc978990c46b1256b3)]*
  - Clicking items onto a redstone requester no longer builds an order, and a factory gauge off a packager watches its network without ordering.
- Port package orders, logistics networks and package items *[commit by [@Rongmario](https://github.com/Rongmario) in [cce5fc3](https://github.com/Rongmario/Prompt/commit/cce5fc3a1c6d7b900844d3bee4b5c2162550bb25)]*
  - Items buffered inside an existing repackager are no longer read. PackagingRequest and broadcastPackageRequest have new signatures.
- Port contraption controls, elevator floors and blaze burner visuals *[commit by [@Rongmario](https://github.com/Rongmario) in [74e81e0](https://github.com/Rongmario/Prompt/commit/74e81e0255b2fd6180743d9438c7049db84bf72c)]*
  - ClientMotionPacket carries limb swing and new contraption packets are registered, so clients and servers must run the same build.
- Port contraption machines, sails, value boxes and wrench support *[commit by [@Rongmario](https://github.com/Rongmario) in [2d6557a](https://github.com/Rongmario/Prompt/commit/2d6557ac9bbe4bec38310bc7f38d101f51d16dca)]*
  - Saved movement modes, windmill direction and chassis range reset to their defaults. Movers no longer cycle modes on sneak click, and their public cycle and flipDirection methods are removed. Obsidian is unmovable and carts holding a mob spawner cannot be picked up unless the config allows it.
- Port glue selection, mounted storage and storage interfaces *[commit by [@Rongmario](https://github.com/Rongmario) in [a839f40](https://github.com/Rongmario/Prompt/commit/a839f403c8b1b93548327e5eef71725ac5215d31)]*
  - A portable storage interface now needs a second one on the structure, facing it, before anything transfers. Machines on a contraption no longer reach into a carried dispenser or dropper.
- Port Tier 4, fluids and steam power *[commit by [@Rongmario](https://github.com/Rongmario) in [cc050c7](https://github.com/Rongmario/Prompt/commit/cc050c7925ef5af34c51091665a23360ad2f92ed)]*
  - Steam engines need water in their boiler and share its output. Pumps are slower, reach 16 pipes and always push towards their front. Fluid takes time to travel through pipes. Smart pipes placed earlier face the wrong way, because their mounting is stored differently.

### Feature

- Aim at the parts of a block that hang outside its cell *[commit by [@Rongmario](https://github.com/Rongmario) in [acec068](https://github.com/Rongmario/Prompt/commit/acec068864b4fbd253dced05ddd38f51830b0ed9)]*
- Show a blocked frogport and a stock ticker's payments in the overlay *[commit by [@Rongmario](https://github.com/Rongmario) in [d3e2e76](https://github.com/Rongmario/Prompt/commit/d3e2e764cab621482019f6d9ebb42a6b0485eeb4)]*
- Fit brackets onto straight pipes *[commit by [@Rongmario](https://github.com/Rongmario) in [9ecd263](https://github.com/Rongmario/Prompt/commit/9ecd263773c78b15616906110d5b201b4d6341bc)]*
- Hint at a deployer that is holding overflow *[commit by [@Rongmario](https://github.com/Rongmario) in [0d1e634](https://github.com/Rongmario/Prompt/commit/0d1e634c63a1e6ffde6052eec00f8733b9c00dc3)]*
- Colour signal blocks and add the track graph debug view *[commit by [@Rongmario](https://github.com/Rongmario) in [72b3c90](https://github.com/Rongmario/Prompt/commit/72b3c90d212f85f64e14f9f199b2e638d1c81eac)]*
- Join neighbouring table cloths and lay them in a row *[commit by [@Rongmario](https://github.com/Rongmario) in [ffebb13](https://github.com/Rongmario/Prompt/commit/ffebb131cbd74025b6af280e87aa844b7f6fac05)]*
- Show shop trades and shopping lists in the hotbar row *[commit by [@Rongmario](https://github.com/Rongmario) in [50eab0f](https://github.com/Rongmario/Prompt/commit/50eab0fa64ba5cfa857367c2de7ed385c0aee36c)]*
- Cut copycats from the worn block's own model *[commit by [@Rongmario](https://github.com/Rongmario) in [efa13f0](https://github.com/Rongmario/Prompt/commit/efa13f06837d670cb30cbce99f3e19402bffa9f9)]*
- Open the wrench's block rotation menu *[commit by [@Rongmario](https://github.com/Rongmario) in [c98625e](https://github.com/Rongmario/Prompt/commit/c98625e7984da08cd81552764a51a88dffe18fd3)]*
- Put the OpenGL version and Flywheel backend in the debug report *[commit by [@Rongmario](https://github.com/Rongmario) in [71d09d5](https://github.com/Rongmario/Prompt/commit/71d09d570a616c596c6a549eb126664539bcfba3)]*
- Add the kinetic debugger behind a client option *[commit by [@Rongmario](https://github.com/Rongmario) in [e8ead2b](https://github.com/Rongmario/Prompt/commit/e8ead2be407b75e23b05b554fb86bb99a638b78e)]*
- Show what a blueprint crafts and what track and chain cost *[commit by [@Rongmario](https://github.com/Rongmario) in [9555519](https://github.com/Rongmario/Prompt/commit/9555519774ffe37d67338af658ca38d9bb25bc1e)]*
- Hat train conductors and seated shopkeepers *[commit by [@Rongmario](https://github.com/Rongmario) in [42cc56b](https://github.com/Rongmario/Prompt/commit/42cc56ba9be0255e8963090d8aa25ffbcef8deb9)]*
- Aim the potato cannon and worldshaper, and show grit while sanding *[commit by [@Rongmario](https://github.com/Rongmario) in [85f0528](https://github.com/Rongmario/Prompt/commit/85f0528782a863eb4654ae55b929d66136cfc839)]*
- Outline the worldshaper's brush and draw its beam *[commit by [@Rongmario](https://github.com/Rongmario) in [9714732](https://github.com/Rongmario/Prompt/commit/971473224bc447d5626fea9f9e212dcff95220d9)]*
- Draw the symmetry wand's mirror in the world *[commit by [@Rongmario](https://github.com/Rongmario) in [7ae2e16](https://github.com/Rongmario/Prompt/commit/7ae2e160b160b48f1c99239f3ed990360c09c975)]*
- Animate the symmetry wand, worldshaper and sand paper in hand *[commit by [@Rongmario](https://github.com/Rongmario) in [500f6d7](https://github.com/Rongmario/Prompt/commit/500f6d753df97dadb120638a27e2fa13910fe5e9)]*
- Reach the extendo grip's linkage out as its holder swings *[commit by [@Rongmario](https://github.com/Rongmario) in [6ea5aab](https://github.com/Rongmario/Prompt/commit/6ea5aab23905974940a3fd3b4d68d46f43676a65)]*
- Fly potato cannon ammunition as Create does *[commit by [@Rongmario](https://github.com/Rongmario) in [65ba7a6](https://github.com/Rongmario/Prompt/commit/65ba7a6b6d7f4bbae10955c399701e2eccade83c)]*
- Turn the wrench's cog and animate the potato cannon *[commit by [@Rongmario](https://github.com/Rongmario) in [53cb298](https://github.com/Rongmario/Prompt/commit/53cb298c0df58415c79e75ea23e1ad6041a31ed5)]*
- Outline what a chassis will move while a wrench is on it *[commit by [@Rongmario](https://github.com/Rongmario) in [082f14f](https://github.com/Rongmario/Prompt/commit/082f14fda911b84277b5bda1f17ee632cada8267)]*
- Scroll the large bogey's drive belt with its wheels *[commit by [@Rongmario](https://github.com/Rongmario) in [c857002](https://github.com/Rongmario/Prompt/commit/c857002a5170f88b2d197873c60a1977fe880127)]*
- Stand vessels up on belts and depots and shadow belt items *[commit by [@Rongmario](https://github.com/Rongmario) in [8c56615](https://github.com/Rongmario/Prompt/commit/8c56615c3549fa5aa02778f08346664fac34ecd4)]*
- Animate the spout nozzle and fill out the basin *[commit by [@Rongmario](https://github.com/Rongmario) in [c2a75da](https://github.com/Rongmario/Prompt/commit/c2a75da7fca67b0a783e74b8f5e0253fc5474eef)]*
- Puff air from chutes, backtanks and potato cannons *[commit by [@Rongmario](https://github.com/Rongmario) in [30606b7](https://github.com/Rongmario/Prompt/commit/30606b76ec712b746a7c01e613e4b589b050a30a)]*
- Throw sparks and steam from train wheels *[commit by [@Rongmario](https://github.com/Rongmario) in [fd38734](https://github.com/Rongmario/Prompt/commit/fd38734ee0184a13e7df586ddce0555f59578c4c)]*
- Work steam engines and gauge boilers *[commit by [@Rongmario](https://github.com/Rongmario) in [581e248](https://github.com/Rongmario/Prompt/commit/581e248574604f45769c9f2ced344720eca8994d)]*
- Give stickers their slime sound and particles *[commit by [@Rongmario](https://github.com/Rongmario) in [a309dfc](https://github.com/Rongmario/Prompt/commit/a309dfc55baddf687d469a9da1d65ca400f5c386)]*
- Spray fluid particles from pipes, spouts, basins and hose pulleys *[commit by [@Rongmario](https://github.com/Rongmario) in [f87ed65](https://github.com/Rongmario/Prompt/commit/f87ed659ce4362065745668dad9c1df4131a2afe)]*
- Puff on overstress and show which way components turn *[commit by [@Rongmario](https://github.com/Rongmario) in [d3b8eab](https://github.com/Rongmario/Prompt/commit/d3b8eabb02a89821683ec2d6632f16cc7a8ca483)]*
- Carry wisps along a fan's air and give the nozzle its effects *[commit by [@Rongmario](https://github.com/Rongmario) in [0acad6f](https://github.com/Rongmario/Prompt/commit/0acad6f52bd321b0f55ec31b1e070e2a2f59707a)]*
- Case and dye mechanical belts *[commit by [@Rongmario](https://github.com/Rongmario) in [baca7c0](https://github.com/Rongmario/Prompt/commit/baca7c010005ea6eb27bdf4d0206757e9d9e2811)]*
- Show train drivers a speed bar, throttle mark and station prompts *[commit by [@Rongmario](https://github.com/Rongmario) in [6595ba4](https://github.com/Rongmario/Prompt/commit/6595ba49fd4c65eaf4f33ec7baae51cda91121fa)]*
- Draw backtanks and show how much air is left *[commit by [@Rongmario](https://github.com/Rongmario) in [acc3a24](https://github.com/Rongmario/Prompt/commit/acc3a2411e66c946f0aeed16ae213bded4a70936)]*
- Draw pipe rims, drains, collars and junction casings *[commit by [@Rongmario](https://github.com/Rongmario) in [97fe55f](https://github.com/Rongmario/Prompt/commit/97fe55f5bd2bbfe14750443217f991ca721aafaa)]*
- Join tank walls and move the level smoothly *[commit by [@Rongmario](https://github.com/Rongmario) in [5444c56](https://github.com/Rongmario/Prompt/commit/5444c56ff62048cebe119b9d4874fc668c9d03b3)]*
- Animate the crafter chain *[commit by [@Rongmario](https://github.com/Rongmario) in [6439bc4](https://github.com/Rongmario/Prompt/commit/6439bc410620dcddd6239ad562cb0ed8b98b1fb7)]*
- Give machines their running sounds *[commit by [@Rongmario](https://github.com/Rongmario) in [81ffcd1](https://github.com/Rongmario/Prompt/commit/81ffcd1df04c30b3c58b5ee110c0e76f035426bd)]*
- Animate drills, saws, harvesters and deployers on contraptions *[commit by [@Rongmario](https://github.com/Rongmario) in [3492567](https://github.com/Rongmario/Prompt/commit/3492567d94445d7eefacc6130d72a0745f137155)]*
- Show the fluid creeping through glass pipes *[commit by [@Rongmario](https://github.com/Rongmario) in [4f8e0cc](https://github.com/Rongmario/Prompt/commit/4f8e0cc33c92d3eb7426ffdefbf5b231e1c66149)]*
- Join framed glass trapdoors and girder poles *[commit by [@Rongmario](https://github.com/Rongmario) in [c4b90ce](https://github.com/Rongmario/Prompt/commit/c4b90cee8107d11b9d68c5ca1919ba41b637a0ba)]*
- Join windows, glass, cut stones, scaffolding and copper roofing *[commit by [@Rongmario](https://github.com/Rongmario) in [36d1b33](https://github.com/Rongmario/Prompt/commit/36d1b33b86dfafc1c22cd0e8e46be690d51a39db)]*
- Join the textures of linear chassis *[commit by [@Rongmario](https://github.com/Rongmario) in [efbec94](https://github.com/Rongmario/Prompt/commit/efbec94085fe804a0dc0761c4e6feb35466d1d93)]*
- Join the textures of vaults, crafters and brass tunnels *[commit by [@Rongmario](https://github.com/Rongmario) in [0e2ae4e](https://github.com/Rongmario/Prompt/commit/0e2ae4e9351c7152f4cf37ab9579af062ca22f74)]*
- Join the textures of casings, gearboxes and encased relays *[commit by [@Rongmario](https://github.com/Rongmario) in [e3f6b69](https://github.com/Rongmario/Prompt/commit/e3f6b6992de36c847fb9b23df652a0a252ddc91d)]*
- Draw minecart and carriage couplings *[commit by [@Rongmario](https://github.com/Rongmario) in [5d16093](https://github.com/Rongmario/Prompt/commit/5d160932ee5908027aff567cadb3d5a9fef6e8cf)]*
- Draw the hose and elevator pulleys, and turn every pulley's shaft *[commit by [@Rongmario](https://github.com/Rongmario) in [db0cd01](https://github.com/Rongmario/Prompt/commit/db0cd01aeb551028d61627a1901c623396f707d9)]*
- Slow client movers to the server's tick rate *[commit by [@Rongmario](https://github.com/Rongmario) in [fce28b5](https://github.com/Rongmario/Prompt/commit/fce28b5d9069390b04d06a04a40901e0ac834cc0)]*
- Move the analog lever and desk bell, and light powered redstone links *[commit by [@Rongmario](https://github.com/Rongmario) in [7315e8b](https://github.com/Rongmario/Prompt/commit/7315e8bd4f106fd65250707b7a842cea32a0f90b)]*
- Give trains their sounds, horn and camera distance *[commit by [@Rongmario](https://github.com/Rongmario) in [58dd778](https://github.com/Rongmario/Prompt/commit/58dd778796a9d8388134f6d02068885bb934cc60)]*
- Sound the steam whistle from its boiler *[commit by [@Rongmario](https://github.com/Rongmario) in [eb5f7b5](https://github.com/Rongmario/Prompt/commit/eb5f7b5ba49ca8aee90702704b2c67d5e0bd1843)]*
- Add Create's advancements *[commit by [@Rongmario](https://github.com/Rongmario) in [8d04147](https://github.com/Rongmario/Prompt/commit/8d041478bc3339b7d19ea38ae9df496c9996daff)]*
- Add waxed copper roofing and let the rest weather *[commit by [@Rongmario](https://github.com/Rongmario) in [5c825a4](https://github.com/Rongmario/Prompt/commit/5c825a4f66c6beb98287493f1b4365a9d8003d4f)]*
- Show trains on JourneyMap and Xaero's World Map *[commit by [@Rongmario](https://github.com/Rongmario) in [83cde5a](https://github.com/Rongmario/Prompt/commit/83cde5a6c221186728c4a380113bc9e1def916e1)]*
- Expose machines to ComputerCraft *[commit by [@Rongmario](https://github.com/Rongmario) in [e53c6db](https://github.com/Rongmario/Prompt/commit/e53c6dbe0a1f8d4e814d31eb04d155e1de166e0c)]*
- Wear goggles and backtanks in Baubles slots *[commit by [@Rongmario](https://github.com/Rongmario) in [604e67c](https://github.com/Rongmario/Prompt/commit/604e67c55318ea80d8a1b996078c566468825017)]*
- Work with the ores, dusts and casting tables of other mods *[commit by [@Rongmario](https://github.com/Rongmario) in [c6a224e](https://github.com/Rongmario/Prompt/commit/c6a224e4f84d1a16c328842ea93aa63c14aee5fe)]*
- Let packs name windmill sails and wrenchable blocks *[commit by [@Rongmario](https://github.com/Rongmario) in [f68cb90](https://github.com/Rongmario/Prompt/commit/f68cb90b95b634b8d1675ec66d49f814cea6d3f9)]*
- Print the entities of a schematic *[commit by [@Rongmario](https://github.com/Rongmario) in [6d3dbd0](https://github.com/Rongmario/Prompt/commit/6d3dbd0819bc10eb54f981d87a65bdbd298af173)]*
- Mark stations on maps *[commit by [@Rongmario](https://github.com/Rongmario) in [97b7b8a](https://github.com/Rongmario/Prompt/commit/97b7b8ad537b2689a554ae396e2f1c6b07161c98)]*
- Add the /create commands *[commit by [@Rongmario](https://github.com/Rongmario) in [d1f53b3](https://github.com/Rongmario/Prompt/commit/d1f53b3e1cfb6b2d22d02e9837554752916d9e21)]*
- Let other mods say how their moved blocks turn *[commit by [@Rongmario](https://github.com/Rongmario) in [7b5d971](https://github.com/Rongmario/Prompt/commit/7b5d971acd70dc23cb3ab4049f197e4aeb8c3ccf)]*
- Read Storage Drawers capacity in the threshold switch *[commit by [@Rongmario](https://github.com/Rongmario) in [db8fe7e](https://github.com/Rongmario/Prompt/commit/db8fe7ee26c46357be286c170e16c7fdf6ea3f92)]*
- Fill ghost slots and blueprints from HEI *[commit by [@Rongmario](https://github.com/Rongmario) in [7942fb8](https://github.com/Rongmario/Prompt/commit/7942fb89dbbe160986572e66adfe34fa68af1167)]*
- Build schematics with the schematicannon *[commit by [@Rongmario](https://github.com/Rongmario) in [9eb307a](https://github.com/Rongmario/Prompt/commit/9eb307a9a27dc74dbb063addabea886685097dc5)]*
- Save schematics with the schematic and quill *[commit by [@Rongmario](https://github.com/Rongmario) in [4d92cfb](https://github.com/Rongmario/Prompt/commit/4d92cfb1bcd270681d97e6dfd9ed43b9642d7e92)]*
- Print schematics with deployers on contraptions *[commit by [@Rongmario](https://github.com/Rongmario) in [dd2aac2](https://github.com/Rongmario/Prompt/commit/dd2aac231f97a9fc9878491192e8491c3975b997)]*
- Print schematics, with their costs and safe block entity data *[commit by [@Rongmario](https://github.com/Rongmario) in [74385c4](https://github.com/Rongmario/Prompt/commit/74385c4c73b5cf380c9c079396fc41a0f3699d3d)]*
- Preview held schematics and move them about *[commit by [@Rongmario](https://github.com/Rongmario) in [5e2ac73](https://github.com/Rongmario/Prompt/commit/5e2ac7309b40d8f9bb3a1c32f1cd5f73afe4f743)]*
- Upload schematic files through the schematic table *[commit by [@Rongmario](https://github.com/Rongmario) in [0d23001](https://github.com/Rongmario/Prompt/commit/0d230018295cc7db06ddaef0ac63d7b9d8f50f03)]*
- Read structure files saved by 1.12.2 or modern versions *[commit by [@Rongmario](https://github.com/Rongmario) in [4b7a1a3](https://github.com/Rongmario/Prompt/commit/4b7a1a371c46f4e36e0351f5664313ab159510d9)]*
- Join the faces of neighbouring train trapdoors *[commit by [@Rongmario](https://github.com/Rongmario) in [8195b0d](https://github.com/Rongmario/Prompt/commit/8195b0d13666c6e929cc22490d60539cb750e55d)]*
- Open doors at train stations and elevator floors *[commit by [@Rongmario](https://github.com/Rongmario) in [8ad1e50](https://github.com/Rongmario/Prompt/commit/8ad1e50919877f8a6f177893003a20ee58e521ed)]*
- Slide and fold the doors open, with double doors moving together *[commit by [@Rongmario](https://github.com/Rongmario) in [8129ed7](https://github.com/Rongmario/Prompt/commit/8129ed799fb9724b1260000e27c46dedbfe5491f)]*
- Add the mangrove, cherry, bamboo, crimson and warped windows *[commit by [@Rongmario](https://github.com/Rongmario) in [d0e27ac](https://github.com/Rongmario/Prompt/commit/d0e27ac5b9b7de1c22fdc3c8d08ab829a65b85d7)]*
- Give cuckoo clocks their doors, figures and surprise *[commit by [@Rongmario](https://github.com/Rongmario) in [5955042](https://github.com/Rongmario/Prompt/commit/5955042e0a43d875c2d4c0a6fce4b515282cf34b)]*
- Build water wheels from any planks *[commit by [@Rongmario](https://github.com/Rongmario) in [9c53a82](https://github.com/Rongmario/Prompt/commit/9c53a828bbf1e11b4607df0e1353d234ea48e495)]*
- Fit brackets onto shafts and cogwheels *[commit by [@Rongmario](https://github.com/Rongmario) in [ddbe4dc](https://github.com/Rongmario/Prompt/commit/ddbe4dcc8831af64a0424fcddc784446b7a560b3)]*
- Add placement helpers with a ghost preview *[commit by [@Rongmario](https://github.com/Rongmario) in [d650372](https://github.com/Rongmario/Prompt/commit/d65037258089d81ceda64533afae364fc6d4dfa3)]*
- Give toolboxes their radial menu and dyeing in the world *[commit by [@Rongmario](https://github.com/Rongmario) in [63d9cc4](https://github.com/Rongmario/Prompt/commit/63d9cc4780ecf8cbd83438ee1f7a197e9fb79703)]*
- Give the clipboard its full editor and let it copy machine settings *[commit by [@Rongmario](https://github.com/Rongmario) in [1b7f4ca](https://github.com/Rongmario/Prompt/commit/1b7f4ca5e4661c319210df701f940a3021939751)]*
- Dye nixie tubes, reverse them on walls and light them as signals *[commit by [@Rongmario](https://github.com/Rongmario) in [ea0457e](https://github.com/Rongmario/Prompt/commit/ea0457e11456bf1175cb6a0bb75952eaeab6ecf6)]*
- Run tools on backtank air and finish the diving gear *[commit by [@Rongmario](https://github.com/Rongmario) in [496f1a9](https://github.com/Rongmario/Prompt/commit/496f1a9ad55cadbe0677c501454967ac38e2841c)]*
- Finish the wrench, bells, fertilizer and cardboard set *[commit by [@Rongmario](https://github.com/Rongmario) in [600d0f5](https://github.com/Rongmario/Prompt/commit/600d0f50d6fe33df669d8dc419c938468f4b2995)]*
- Run trains through nether portals *[commit by [@Rongmario](https://github.com/Rongmario) in [fc4a191](https://github.com/Rongmario/Prompt/commit/fc4a191b9bc8f0268e873816c70c056c7fdd0d58)]*
- Pave under placed track *[commit by [@Rongmario](https://github.com/Rongmario) in [83ba411](https://github.com/Rongmario/Prompt/commit/83ba4112d9e5e47bd186a2aa1997274dd576c328)]*
- Hold both blocks where curves cross *[commit by [@Rongmario](https://github.com/Rongmario) in [d5513d6](https://github.com/Rongmario/Prompt/commit/d5513d632bbd0e354c12108c2e99e1de20a6227d)]*
- Raise a station flag and hand out schedules on arrival *[commit by [@Rongmario](https://github.com/Rongmario) in [00b59bb](https://github.com/Rongmario/Prompt/commit/00b59bb855f6e7b672646a5a9e39d473957e9cf7)]*
- Relocate trains with the wrench *[commit by [@Rongmario](https://github.com/Rongmario) in [b84dc1a](https://github.com/Rongmario/Prompt/commit/b84dc1ae34aff4cbd8a4349255d70f7e4363c8b9)]*
- Roll and turn the bogeys of moving carriages *[commit by [@Rongmario](https://github.com/Rongmario) in [8fb350a](https://github.com/Rongmario/Prompt/commit/8fb350a75e5cd19680b5534e06daf3daf0809896)]*
- Keep a copy of the railway on clients *[commit by [@Rongmario](https://github.com/Rongmario) in [381e7e3](https://github.com/Rongmario/Prompt/commit/381e7e3917d5b8d820428022a05b635b4ce4b9f3)]*
- Edit schedules in a screen *[commit by [@Rongmario](https://github.com/Rongmario) in [a71deaa](https://github.com/Rongmario/Prompt/commit/a71deaa5511bebd1aef396d3a59cd376b75a9cfa)]*
- Drive trains from the controls *[commit by [@Rongmario](https://github.com/Rongmario) in [550e124](https://github.com/Rongmario/Prompt/commit/550e12414a7ca6d1bdf85d081d2cacfe935887db)]*
- Follow assembly rules when placing bogeys *[commit by [@Rongmario](https://github.com/Rongmario) in [db4c75b](https://github.com/Rongmario/Prompt/commit/db4c75b45bf0ccc10e6c888b29cafd7ea461d4f7)]*
- Add cross signals *[commit by [@Rongmario](https://github.com/Rongmario) in [16b8d92](https://github.com/Rongmario/Prompt/commit/16b8d928a0a2613d16be6f0c60e0ea92ebb55471)]*
- Run over entities with fast trains *[commit by [@Rongmario](https://github.com/Rongmario) in [bec67db](https://github.com/Rongmario/Prompt/commit/bec67db903ee4f9de1c04966b2d86588f085d24e)]*
- Filter track observers by train cargo *[commit by [@Rongmario](https://github.com/Rongmario) in [4cb1add](https://github.com/Rongmario/Prompt/commit/4cb1add423d02360b2e4b14e13246b5d39b31829)]*
- Keep a train's name, icon and map colour *[commit by [@Rongmario](https://github.com/Rongmario) in [cc0d5d8](https://github.com/Rongmario/Prompt/commit/cc0d5d8c1579b62edb00c3795274f3da20600982)]*
- Wrench a bogey to change its size *[commit by [@Rongmario](https://github.com/Rongmario) in [ea8e808](https://github.com/Rongmario/Prompt/commit/ea8e808b78e073587855d7440d89a11f179344e5)]*
- Burn fuel from train cargo *[commit by [@Rongmario](https://github.com/Rongmario) in [b6f25f4](https://github.com/Rongmario/Prompt/commit/b6f25f40a927235dd93a5e27e623805dccbf8c13)]*
- Slow trains for curves *[commit by [@Rongmario](https://github.com/Rongmario) in [2b2f287](https://github.com/Rongmario/Prompt/commit/2b2f28755167933086e9b9af665519aa0b2774d6)]*
- Outline and break curved track *[commit by [@Rongmario](https://github.com/Rongmario) in [2464e64](https://github.com/Rongmario/Prompt/commit/2464e64a62c77c8ba87224c34de4f364dad2dadb)]*
- Draw curved track and use Create's track models *[commit by [@Rongmario](https://github.com/Rongmario) in [cd6aebf](https://github.com/Rongmario/Prompt/commit/cd6aebf23425ad7c0366af7a7a38ac6d3b9bef42)]*
- Curved track data, curve end blocks and curved graph edges *[commit by [@Rongmario](https://github.com/Rongmario) in [5fba363](https://github.com/Rongmario/Prompt/commit/5fba363c9caf648bb6e8c734b93130c8eb00d6c0)]*
- Order a clipboard list, sync the stock keeper search and dress the burner keeper *[commit by [@Rongmario](https://github.com/Rongmario) in [f05cbb4](https://github.com/Rongmario/Prompt/commit/f05cbb443439fea0f227e5051ca1368e6d51fe7e)]*
- Port vault placement and comparator, cased chutes and chute shapes *[commit by [@Rongmario](https://github.com/Rongmario) in [93f7ff6](https://github.com/Rongmario/Prompt/commit/93f7ff6bfc823d07e5d1ba29f5b94de0bf6c76b9)]*
- Draw the packager, table cloth price tags and shop prices *[commit by [@Rongmario](https://github.com/Rongmario) in [fcf5c2e](https://github.com/Rongmario/Prompt/commit/fcf5c2e560113b2d05ea2af8aa8694396bb04f1d)]*
- Order crafting recipes from the stock keeper *[commit by [@Rongmario](https://github.com/Rongmario) in [9bf9028](https://github.com/Rongmario/Prompt/commit/9bf90288ed5355f6ae73c98f26f26d16d3f09bcb)]*
- Ride a chain conveyor with the wrench *[commit by [@Rongmario](https://github.com/Rongmario) in [afa4a89](https://github.com/Rongmario/Prompt/commit/afa4a892d7670082c1e182798a0f3313ba22496d)]*
- Read package addresses with a display link *[commit by [@Rongmario](https://github.com/Rongmario) in [c0d6ebe](https://github.com/Rongmario/Prompt/commit/c0d6ebec7c9967f762ad97486ae8b015a12f7324)]*
- Port Tier 3, item movement and machine control *[commit by [@Rongmario](https://github.com/Rongmario) in [0e4eb9d](https://github.com/Rongmario/Prompt/commit/0e4eb9de0ee1382d1b47cee646dfc01534452bf1)]*

### Bug Fix

- Give breakers on carts and trains Create's minimum speed and grace period *[commit by [@Rongmario](https://github.com/Rongmario) in [368b648](https://github.com/Rongmario/Prompt/commit/368b648ba0591965e34f9e5fde402073626c43a0)]*
- Light the encased fan's shaft and propeller from their own sides *[commit by [@Rongmario](https://github.com/Rongmario) in [c419ba3](https://github.com/Rongmario/Prompt/commit/c419ba31cb6fc6449dfbae151d11244743a19162)]*
- Draw bare copycats as the copycat base cut to shape *[commit by [@Rongmario](https://github.com/Rongmario) in [6a3b3d3](https://github.com/Rongmario/Prompt/commit/6a3b3d38935f485178b8f4d528fc0e5d8128d3a4)]*
- Match Create's shaft, cogwheel and gauge shapes *[commit by [@Rongmario](https://github.com/Rongmario) in [d785c68](https://github.com/Rongmario/Prompt/commit/d785c688c9f43a570995b7a621d97563811e32a3)]*
- Sound the pickup when emptying a basin by hand *[commit by [@Rongmario](https://github.com/Rongmario) in [7411191](https://github.com/Rongmario/Prompt/commit/741119113e67b600f707faab69d23cbd528f4bb5)]*
- Draw chests, signs and banners on moving structures *[commit by [@Rongmario](https://github.com/Rongmario) in [4240e4d](https://github.com/Rongmario/Prompt/commit/4240e4d131a6aa401a38966c47546c1c9efa503d)]*
- Turn chassis and vault sheets the right way on every face *[commit by [@Rongmario](https://github.com/Rongmario) in [7db1326](https://github.com/Rongmario/Prompt/commit/7db132636e9d1e23c377430958ec5e4b7fc17205)]*
- Draw large block entities from as far and as wide as Create does *[commit by [@Rongmario](https://github.com/Rongmario) in [eb432c1](https://github.com/Rongmario/Prompt/commit/eb432c10e14de308f3981d9e42895b20029a8773)]*
- Keep javadoc off the sources inside CC: Tweaked's jar *[commit by [@Rongmario](https://github.com/Rongmario) in [60c9d5c](https://github.com/Rongmario/Prompt/commit/60c9d5cffe10aa787fce7ee9bc98ef9ca9070e8e)]*
- Turn levers and other mounted blocks on tipped contraptions *[commit by [@Rongmario](https://github.com/Rongmario) in [6250c42](https://github.com/Rongmario/Prompt/commit/6250c428d459d5f97c7ffbae65c756e5445a28e2)]*
- Keep a valve handle's setting when it is dyed *[commit by [@Rongmario](https://github.com/Rongmario) in [c952ebf](https://github.com/Rongmario/Prompt/commit/c952ebf3141db2b40069319b9bf22936a68e029f)]*
- Correct light, beacon, fire and creative tab behaviour *[commit by [@Rongmario](https://github.com/Rongmario) in [79fdab8](https://github.com/Rongmario/Prompt/commit/79fdab8d1a52fcb7472a9f8edb977b0aa29b64c2)]*
- Keep seated mobs with their carriage *[commit by [@Rongmario](https://github.com/Rongmario) in [c203a86](https://github.com/Rongmario/Prompt/commit/c203a86f0427e290840ac801b79e2201eac87548)]*
- Signal turning, diagonal routing and saved signal waits *[commit by [@Rongmario](https://github.com/Rongmario) in [cdb0d8f](https://github.com/Rongmario/Prompt/commit/cdb0d8fd608c041c774f0119862c9f82ee730f36)]*
- Give the item hatch its shape, sound and messages *[commit by [@Rongmario](https://github.com/Rongmario) in [103b3be](https://github.com/Rongmario/Prompt/commit/103b3be7bb00d93a297bd5a22166777db4bf7c6f)]*
- **client**: Stop soul flame particles crashing the client *[commit by [@Rongmario](https://github.com/Rongmario) in [5adb24e](https://github.com/Rongmario/Prompt/commit/5adb24e5ca314a69efeb3e8b985b6d437342019b)]*

### Documentation

- Update the README for what has landed since 0.1.0-beta *[commit by [@Rongmario](https://github.com/Rongmario) in [2c19d01](https://github.com/Rongmario/Prompt/commit/2c19d018233fd7f1756c8cb514132d662ce4ad26)]*

### Testing

- Check that a basin gives its ingredient back *[commit by [@Rongmario](https://github.com/Rongmario) in [abe5e26](https://github.com/Rongmario/Prompt/commit/abe5e26f7ecfe5d863a14bd5c004d90ad2af17a1)]*

**Full Changelog**: https://github.com/Rongmario/Prompt/compare/0.1.0-beta...0.2.0

## 0.1.0-beta - 2026-12-25

> [!WARNING]
> This version has breaking changes! More details below.

### Breaking Changes

- Relicense under MIT *[commit by [@Rongmario](https://github.com/Rongmario) in [9372b23](https://github.com/Rongmario/Prompt/commit/9372b23ae548bea1b45a31174e06b556b3c6315f)]*
- **backport**: Replace DataFixerUpper with NbtCodec *[commit by [@Rongmario](https://github.com/Rongmario) in [97cd766](https://github.com/Rongmario/Prompt/commit/97cd766640b3983ec56c1eedcb0494dafd020861)]*
  - NbtOps, ByteBufCodecs.fromCodec and the unused NBT codecs are gone, and DataComponentType takes an NbtCodec.
- Port Tier 2 production and recipes *[commit by [@Rongmario](https://github.com/Rongmario) in [a2b43b2](https://github.com/Rongmario/Prompt/commit/a2b43b22b9ae1e5a28f962f6c7e354e310e9ed37)]*
  - Fans no longer blast over fire or magma, and blasting destroys food and unsmeltable items. Drains take items from their sides only, and an item held by a drain placed before this change is lost. A wrench on the pole switches a deployer's mode in place of sneaking with an empty hand. Saws no longer cut planks, chests, flowers or grass.
- **processing**: Work items on belts and depots with Create's recipes *[commit by [@Rongmario](https://github.com/Rongmario) in [fad3017](https://github.com/Rongmario/Prompt/commit/fad30174b4e1bf3380300a50a77147615b962b32)]*
  - A spout works two blocks below itself. Recipes that were written in code have new names, such as prompt:pressing/sugar_cane for prompt:pressing/reeds.
- Register everything under the prompt namespace *[commit by [@Rongmario](https://github.com/Rongmario) in [27884cc](https://github.com/Rongmario/Prompt/commit/27884ccfc994e38ea0d03daf4c39b75b08eecef7)]*

### Feature

- **client**: Instance block entity models through CrankShaft *[commit by [@Rongmario](https://github.com/Rongmario) in [52e2935](https://github.com/Rongmario/Prompt/commit/52e2935a81fb095593a73caa0eed6d8134c848a0)]*
- **backport**: Record block entity models for an instancing backend *[commit by [@Rongmario](https://github.com/Rongmario) in [588aaf2](https://github.com/Rongmario/Prompt/commit/588aaf28e7e3ea70934cb69775dbd9ed6d39251a)]*
- **compat**: Show machine recipes in HEI *[commit by [@Rongmario](https://github.com/Rongmario) in [9c5bcc2](https://github.com/Rongmario/Prompt/commit/9c5bcc2fd2f1c1843c3d36f3906a2fca3dc98fd0)]*
- **lang**: Move shown text to language keys in English and Traditional Chinese *[commit by [@Rongmario](https://github.com/Rongmario) in [40a4cad](https://github.com/Rongmario/Prompt/commit/40a4cadd29228dc25c06fda8f55cf51a27e260ce)]*
- **recipes**: Add crafting and smelting recipes for survival *[commit by [@Rongmario](https://github.com/Rongmario) in [13d4306](https://github.com/Rongmario/Prompt/commit/13d4306380a1fb01ef1abbbfe54d7b23f93fc76c)]*
- **worldgen**: Generate zinc, copper and layered stone *[commit by [@Rongmario](https://github.com/Rongmario) in [f101dc7](https://github.com/Rongmario/Prompt/commit/f101dc7a4b88653862f43db0a51f0f8350976867)]*
- **kinetics**: Draw every relay turning at its own speed *[commit by [@Rongmario](https://github.com/Rongmario) in [543b816](https://github.com/Rongmario/Prompt/commit/543b81621118e01909e6eff7a2b3468b6bafc693)]*
- **recipes**: Register Create's tags as ore dictionary names *[commit by [@Rongmario](https://github.com/Rongmario) in [a279dfc](https://github.com/Rongmario/Prompt/commit/a279dfc7f7b4a61c17d8afad178210a26f48712e)]*
- **recipes**: Match ingredients, heat levels and JSON files in processing recipes *[commit by [@Rongmario](https://github.com/Rongmario) in [12497c0](https://github.com/Rongmario/Prompt/commit/12497c0a5981e93462aa6b0901542c909ff8d66c)]*
- **render**: Cache baked models and chain transforms onto them *[commit by [@Rongmario](https://github.com/Rongmario) in [68e0f83](https://github.com/Rongmario/Prompt/commit/68e0f83b2d7370d2eef5ee148d3df99a9c2fd400)]*
- **contraptions**: Let actors draw themselves, read their filter and be switched off *[commit by [@Rongmario](https://github.com/Rongmario) in [b343bca](https://github.com/Rongmario/Prompt/commit/b343bcafe669b1ec9281674ec05cd3cb5c11ef81)]*
- **sounds**: Register Create's sound events and play them where a stand-in did *[commit by [@Rongmario](https://github.com/Rongmario) in [761cbba](https://github.com/Rongmario/Prompt/commit/761cbba70977b4c05274bc2a56bd34bdb663d833)]*
- **config**: Read Create's settings from config/prompt and hand the server's to joining clients *[commit by [@Rongmario](https://github.com/Rongmario) in [54eff85](https://github.com/Rongmario/Prompt/commit/54eff8516b2f737d345f1e5472ad0482e057e0a1)]*
- **network**: Check settings packets in one place, and add block entity removal and left clicks *[commit by [@Rongmario](https://github.com/Rongmario) in [8012652](https://github.com/Rongmario/Prompt/commit/8012652f5c912029b6aecfb82ddca4a1af2a99e0)]*
- **gui**: Add Create's screen bases, widgets, icons and GUI textures *[commit by [@Rongmario](https://github.com/Rongmario) in [2c1e663](https://github.com/Rongmario/Prompt/commit/2c1e66386ce1b8d056c978ce54302973332a3d6c)]*
- **text**: Port Create's text builder, number format and word wrap *[commit by [@Rongmario](https://github.com/Rongmario) in [f477724](https://github.com/Rongmario/Prompt/commit/f477724c7bcc9cd3b076b0da332cb609b235d91d)]*
- **equipment**: Draw particles from the wand of symmetry to what it mirrors *[commit by [@Rongmario](https://github.com/Rongmario) in [2ab5f74](https://github.com/Rongmario/Prompt/commit/2ab5f7441eff50b075ca9cfae4e10b6510eb4dbd)]*
- **blocks**: Copycat materials, controls riding and chain conveyor chains *[commit by [@Rongmario](https://github.com/Rongmario) in [527f7e5](https://github.com/Rongmario/Prompt/commit/527f7e5baf0b4878a3585c3c357c7f6cd73b3460)]*
- **items**: The rare packages and the honey and chocolate buckets *[commit by [@Rongmario](https://github.com/Rongmario) in [9b3da58](https://github.com/Rongmario/Prompt/commit/9b3da581d17942ab4cf23f0d61ee767b36ef8f89)]*
- **fluids**: Honey and chocolate, and the girder encased shaft *[commit by [@Rongmario](https://github.com/Rongmario) in [a0ea68b](https://github.com/Rongmario/Prompt/commit/a0ea68b19a956e8c339dc198cff763dc40addd22)]*
- **items**: The schematic items, the empty burner and the backtank placeables *[commit by [@Rongmario](https://github.com/Rongmario) in [c84288f](https://github.com/Rongmario/Prompt/commit/c84288fb538eb6e3cfcaf00a7df2827913891a24)]*
- **blocks**: The schematic table, the cannon, the lit burner and cardboard *[commit by [@Rongmario](https://github.com/Rongmario) in [5914101](https://github.com/Rongmario/Prompt/commit/59141010e8862b49efba9ff7ddeec0dfe8833e7b)]*
- **contraptions**: Controls, the plough and the chain conveyor *[commit by [@Rongmario](https://github.com/Rongmario) in [8c654a4](https://github.com/Rongmario/Prompt/commit/8c654a4b21b4efc9645c6322df513321131843e8)]*
- **decoration**: Copycats and the cuckoo clocks *[commit by [@Rongmario](https://github.com/Rongmario) in [68921cf](https://github.com/Rongmario/Prompt/commit/68921cf6f952b2c58ce950c979bfd82724e7a792)]*
- **kinetics**: Steam power, the flywheel and the whistle *[commit by [@Rongmario](https://github.com/Rongmario) in [24fa447](https://github.com/Rongmario/Prompt/commit/24fa447fed0e9bfccd89c14e613d00e0ae46a138)]*
- **fluids**: The valve, smart pipe, hose pulley and portable interfaces *[commit by [@Rongmario](https://github.com/Rongmario) in [8b6267b](https://github.com/Rongmario/Prompt/commit/8b6267b40626196a1354bd566e2c94f81172465f)]*
- **decoration**: Girders, brackets and the placard *[commit by [@Rongmario](https://github.com/Rongmario) in [5d59b93](https://github.com/Rongmario/Prompt/commit/5d59b9392a8b241cc147a915c867e4ec893c1be4)]*
- **decoration**: Bars, ladders, scaffolding, doors and trapdoors *[commit by [@Rongmario](https://github.com/Rongmario) in [1a80a8a](https://github.com/Rongmario/Prompt/commit/1a80a8a26d036b368bcaa36bf1ea66c3aa4baf6d)]*
- **contraptions**: The seats *[commit by [@Rongmario](https://github.com/Rongmario) in [bb9a9c7](https://github.com/Rongmario/Prompt/commit/bb9a9c7bdc2b5227944b0d75c23b9ea052307854)]*
- **decoration**: The windows, their panes and the copper roofing *[commit by [@Rongmario](https://github.com/Rongmario) in [7bb8a9d](https://github.com/Rongmario/Prompt/commit/7bb8a9d308f84f076bdd36395ef174dc81e1293c)]*
- **decoration**: The stone palettes *[commit by [@Rongmario](https://github.com/Rongmario) in [aeee0f6](https://github.com/Rongmario/Prompt/commit/aeee0f67b17b62d7ad3a37586f7ace35ae57a53e)]*
- **decoration**: The casings, metal blocks, ores and glass *[commit by [@Rongmario](https://github.com/Rongmario) in [a9b0238](https://github.com/Rongmario/Prompt/commit/a9b02387a37588fa0b412d943b85e3eed6b3f843)]*
- **kinetics**: The gauges, the turntable and the nozzle *[commit by [@Rongmario](https://github.com/Rongmario) in [76d7799](https://github.com/Rongmario/Prompt/commit/76d779944a89fa6dcb62722cd2ef6a82230dae01)]*
- **processing**: The blaze burner *[commit by [@Rongmario](https://github.com/Rongmario) in [a4cf7ef](https://github.com/Rongmario/Prompt/commit/a4cf7ef1961f9b81a8e3a79a5be4a94a984b625a)]*
- **fluids**: Pipes, the pump, tanks, the spout and the item drain *[commit by [@Rongmario](https://github.com/Rongmario) in [2168406](https://github.com/Rongmario/Prompt/commit/21684068ca0ff498908f397478faf88f9dd91020)]*
- **trains**: The display board *[commit by [@Rongmario](https://github.com/Rongmario) in [490edc4](https://github.com/Rongmario/Prompt/commit/490edc41866ec1db50b5a67101c4648e85a13f4b)]*
- **kinetics**: The mechanical arm *[commit by [@Rongmario](https://github.com/Rongmario) in [3edb328](https://github.com/Rongmario/Prompt/commit/3edb3287a1414d46244e373b651fbdebf4d61969)]*
- **kinetics**: The mechanical crafter *[commit by [@Rongmario](https://github.com/Rongmario) in [0440ee3](https://github.com/Rongmario/Prompt/commit/0440ee385f39f2f3dfda413d14a98c600f057460)]*
- **logistics**: The repackager *[commit by [@Rongmario](https://github.com/Rongmario) in [354a5a6](https://github.com/Rongmario/Prompt/commit/354a5a642ced13eec5dba2936be5b0898a7dfd3d)]*
- **logistics**: Table cloths *[commit by [@Rongmario](https://github.com/Rongmario) in [f72e902](https://github.com/Rongmario/Prompt/commit/f72e902902b4ae8d3ade50276519af79d7fb3fe3)]*
- **logistics**: The factory gauge *[commit by [@Rongmario](https://github.com/Rongmario) in [4f153e6](https://github.com/Rongmario/Prompt/commit/4f153e60163fa838a864ab4ffcc2bd55bb97f173)]*
- **logistics**: The redstone requester *[commit by [@Rongmario](https://github.com/Rongmario) in [c2212a0](https://github.com/Rongmario/Prompt/commit/c2212a0cb93a96f05f8437f799c5925db9362496)]*
- **logistics**: Package ports *[commit by [@Rongmario](https://github.com/Rongmario) in [91fd33b](https://github.com/Rongmario/Prompt/commit/91fd33bdf8d79ac9b3be3750145344710c6dd185)]*
- **logistics**: Stock links and the stock ticker *[commit by [@Rongmario](https://github.com/Rongmario) in [f5c7900](https://github.com/Rongmario/Prompt/commit/f5c79002d54551d187531081efab53f182062914)]*
- **logistics**: Packages and the packager *[commit by [@Rongmario](https://github.com/Rongmario) in [8982bec](https://github.com/Rongmario/Prompt/commit/8982becd74848ad17e4bd038022aebbba296e66b)]*
- **redstone**: The linked controller *[commit by [@Rongmario](https://github.com/Rongmario) in [9559369](https://github.com/Rongmario/Prompt/commit/95593696b563246b2b8c23705d1dd2c5ee3389a8)]*
- **redstone**: Display links with their sources and targets *[commit by [@Rongmario](https://github.com/Rongmario) in [9b5ed58](https://github.com/Rongmario/Prompt/commit/9b5ed586e3793ec49ebb14bca587de28ea87c8c7)]*
- **redstone**: Threshold switch, redstone links and nixie tubes *[commit by [@Rongmario](https://github.com/Rongmario) in [7879743](https://github.com/Rongmario/Prompt/commit/78797438040cdbf4f88851c709ea7da542b9a150)]*
- **redstone**: Levers, diodes, lamps, bells and the content observer *[commit by [@Rongmario](https://github.com/Rongmario) in [5b7d5fc](https://github.com/Rongmario/Prompt/commit/5b7d5fca00ead69842cdbc965a7ab998254220b7)]*
- **logistics**: The weighted ejector *[commit by [@Rongmario](https://github.com/Rongmario) in [ea47bb1](https://github.com/Rongmario/Prompt/commit/ea47bb1b600d908e594ecd7cd59b158863f8842d)]*
- **logistics**: Belt tunnels *[commit by [@Rongmario](https://github.com/Rongmario) in [766f926](https://github.com/Rongmario/Prompt/commit/766f9262127084b669058c4e00b4a486b6e43e36)]*
- **logistics**: Chutes and the item hatch *[commit by [@Rongmario](https://github.com/Rongmario) in [23c9e80](https://github.com/Rongmario/Prompt/commit/23c9e8054b7e2dc16d30dadb264a4a50cefe4661)]*
- **logistics**: Funnels *[commit by [@Rongmario](https://github.com/Rongmario) in [017e5fb](https://github.com/Rongmario/Prompt/commit/017e5fb01f37153f80bbac65897e76bbacff143b)]*
- **logistics**: Storage blocks and the depot *[commit by [@Rongmario](https://github.com/Rongmario) in [55ef232](https://github.com/Rongmario/Prompt/commit/55ef232fbc725e241a05e16ad46c371bda425d05)]*
- **logistics**: The filter items *[commit by [@Rongmario](https://github.com/Rongmario) in [5db4cd7](https://github.com/Rongmario/Prompt/commit/5db4cd78e39e74291e459d8b1230e330afde55da)]*
- **equipment**: Bells, the worldshaper, and the last loose items *[commit by [@Rongmario](https://github.com/Rongmario) in [d80b57e](https://github.com/Rongmario/Prompt/commit/d80b57ef6d3edfde3ebe22f5167f65bb58a0ac21)]*
- **equipment**: Symmetry wand, crafting blueprint and the cardboard set *[commit by [@Rongmario](https://github.com/Rongmario) in [5d51e0f](https://github.com/Rongmario/Prompt/commit/5d51e0f31f8bcaed592df90eea4c50a24d050c02)]*
- **equipment**: Sandpaper, the potato cannon, the backtank and diving gear *[commit by [@Rongmario](https://github.com/Rongmario) in [123d428](https://github.com/Rongmario/Prompt/commit/123d428a5a3c7412a61099dd18fbe2756943688e)]*
- **items**: Create's ingredients and foods *[commit by [@Rongmario](https://github.com/Rongmario) in [6665cc5](https://github.com/Rongmario/Prompt/commit/6665cc5bfd5f83cbfcceee55d64c5a12ceffeb54)]*
- **equipment**: The clipboard *[commit by [@Rongmario](https://github.com/Rongmario) in [4740810](https://github.com/Rongmario/Prompt/commit/4740810fe74f96c50fdc14fd41e851c12c45bb39)]*
- **equipment**: The toolbox, and the first screen *[commit by [@Rongmario](https://github.com/Rongmario) in [70565ad](https://github.com/Rongmario/Prompt/commit/70565ad77063657c68fb3cfad5938714be5c9df9)]*
- **equipment**: The extendo grip, tree fertilizer and builder's tea *[commit by [@Rongmario](https://github.com/Rongmario) in [6f56318](https://github.com/Rongmario/Prompt/commit/6f563188dc8b77f12c2cd5ea200cd540b15bbc12)]*
- **assets**: Fetch what stage 7 never had, so nothing renders as a missing model *[commit by [@Rongmario](https://github.com/Rongmario) in [4b2239b](https://github.com/Rongmario/Prompt/commit/4b2239bf99a9f926193c7a4b5188cdba3617eec0)]*
- **equipment**: The wrench and the goggles *[commit by [@Rongmario](https://github.com/Rongmario) in [0622365](https://github.com/Rongmario/Prompt/commit/0622365466763e0ba228161d3dea1743a494644e)]*
- **trains**: A switch block, so a train can take either road *[commit by [@Rongmario](https://github.com/Rongmario) in [dc93466](https://github.com/Rongmario/Prompt/commit/dc93466111eceaa856452eeb2d43e2b3f4e9ec02)]*
- **trains**: Stations, signals, observers and schedules *[commit by [@Rongmario](https://github.com/Rongmario) in [68d08c0](https://github.com/Rongmario/Prompt/commit/68d08c049064cb47495b6b23b21244cf7bb5c835)]*
- **trains**: The train, its carriages and navigation *[commit by [@Rongmario](https://github.com/Rongmario) in [16c55a6](https://github.com/Rongmario/Prompt/commit/16c55a61324ae3c846729a14d233f2847793a8c5)]*
- **trains**: Bogeys, the carriage contraption and the travelling point *[commit by [@Rongmario](https://github.com/Rongmario) in [55b03f5](https://github.com/Rongmario/Prompt/commit/55b03f532d430fe7325b38df843c218d436410a1)]*
- **trains**: Track block and the track graph *[commit by [@Rongmario](https://github.com/Rongmario) in [559a11b](https://github.com/Rongmario/Prompt/commit/559a11b022141fbdcf6ffd0a998ddc80fe62823c)]*
- **contraptions**: Minecart coupling, controller rail and cart pickup *[commit by [@Rongmario](https://github.com/Rongmario) in [42cbf77](https://github.com/Rongmario/Prompt/commit/42cbf77469714edf367ad2239ad9959b13baa353)]*
- **contraptions**: Elevator pulley, contacts and columns *[commit by [@Rongmario](https://github.com/Rongmario) in [4efc992](https://github.com/Rongmario/Prompt/commit/4efc9926c2bdcb920ff90df75ccf9d433beea040)]*
- **contraptions**: Gantry shaft and carriage *[commit by [@Rongmario](https://github.com/Rongmario) in [2635156](https://github.com/Rongmario/Prompt/commit/2635156437936fe6314d3c26719c0fabf4d351b9)]*
- **contraptions**: Mounted storage, carts and the two other bearings *[commit by [@Rongmario](https://github.com/Rongmario) in [8344567](https://github.com/Rongmario/Prompt/commit/8344567380df9767c31bdb753dbde0b59340f2d7)]*
- **contraptions**: Collide and interact with moving structures *[commit by [@Rongmario](https://github.com/Rongmario) in [d0c4377](https://github.com/Rongmario/Prompt/commit/d0c43772c71e65799b5e9eca7cdf243781252329)]*
- **collision**: Add the oriented box sweep module *[commit by [@Rongmario](https://github.com/Rongmario) in [acd3406](https://github.com/Rongmario/Prompt/commit/acd34067cfca67d94e6117f3ff296c541c3d3b04)]*
- **contraptions**: Port the movement behaviours *[commit by [@Rongmario](https://github.com/Rongmario) in [1c482b1](https://github.com/Rongmario/Prompt/commit/1c482b1835e7f96c5767dee8ee2106ae87a22843)]*
- **contraptions**: Port the piston, pulley and bearing *[commit by [@Rongmario](https://github.com/Rongmario) in [1c060a8](https://github.com/Rongmario/Prompt/commit/1c060a8d7280fdae1f6370f3bb7f19026728d74a)]*
- **contraptions**: Port the contraption entity and its renderer *[commit by [@Rongmario](https://github.com/Rongmario) in [988685b](https://github.com/Rongmario/Prompt/commit/988685b0e5e132653a28f37bd09f95c47a6138d6)]*
- **contraptions**: Port the capture search *[commit by [@Rongmario](https://github.com/Rongmario) in [88b8944](https://github.com/Rongmario/Prompt/commit/88b8944c13d132bfffc69387fc52a87af8649370)]*
- **contraptions**: Port super glue and add entity registration *[commit by [@Rongmario](https://github.com/Rongmario) in [40ed283](https://github.com/Rongmario/Prompt/commit/40ed2834109cdf5f7a670b4b8926dda801c88e98)]*
- **contraptions**: Port the chassis blocks and the sticker *[commit by [@Rongmario](https://github.com/Rongmario) in [f2adec4](https://github.com/Rongmario/Prompt/commit/f2adec4f5d487195a4b529082b1a535213091d41)]*
- **level**: Split the virtual world into a Cleanroom API module *[commit by [@Rongmario](https://github.com/Rongmario) in [f7fa691](https://github.com/Rongmario/Prompt/commit/f7fa691c7c834487aceadac953dab46ed6205ed2)]*
- **contraptions**: Plan stage 7 and land its foundation *[commit by [@Rongmario](https://github.com/Rongmario) in [35b4812](https://github.com/Rongmario/Prompt/commit/35b48125b1bdc82bf692a4a706e43fa9d1c4b25b)]*
- **kinetics**: Port the sequenced gearshift *[commit by [@Rongmario](https://github.com/Rongmario) in [94fbdf5](https://github.com/Rongmario/Prompt/commit/94fbdf598ca813a4627ad37e8b949e39f4b1afda)]*
- **kinetics**: Port the rotation speed controller *[commit by [@Rongmario](https://github.com/Rongmario) in [a99e62b](https://github.com/Rongmario/Prompt/commit/a99e62b1e1036a4623c21d19d9a3a37cf885c1d6)]*
- **contraptions**: Port the mechanical harvester and roller *[commit by [@Rongmario](https://github.com/Rongmario) in [53830c0](https://github.com/Rongmario/Prompt/commit/53830c04602fecf5815685aac4e7967ef29b2c9c)]*
- **kinetics**: Port the encased fan *[commit by [@Rongmario](https://github.com/Rongmario) in [865965a](https://github.com/Rongmario/Prompt/commit/865965a9c015ece92f54cd8b4f4a63d6b86a41be)]*
- **kinetics**: Port the mechanical drill and the deployer *[commit by [@Rongmario](https://github.com/Rongmario) in [5c7f728](https://github.com/Rongmario/Prompt/commit/5c7f7282580d82118ee71577448c294b3d50738d)]*
- **kinetics**: Port the mechanical saw *[commit by [@Rongmario](https://github.com/Rongmario) in [94764d6](https://github.com/Rongmario/Prompt/commit/94764d6aef3f4ba329e0cc10e00eed5882104f2d)]*
- **kinetics**: Port the mechanical mixer *[commit by [@Rongmario](https://github.com/Rongmario) in [120415d](https://github.com/Rongmario/Prompt/commit/120415d3870f72ad0bf206543d8044fd3c6daae7)]*
- **processing**: Port the basin and the fluid foundation *[commit by [@Rongmario](https://github.com/Rongmario) in [fa12ffc](https://github.com/Rongmario/Prompt/commit/fa12ffc5f36314f157c164a647f77560fe511118)]*
- **kinetics**: Port the millstone and the crushing wheels *[commit by [@Rongmario](https://github.com/Rongmario) in [f1cca86](https://github.com/Rongmario/Prompt/commit/f1cca864b813ae33dae8976a4acc92f66955035d)]*
- **kinetics**: Port the mechanical press *[commit by [@Rongmario](https://github.com/Rongmario) in [1fdcf2e](https://github.com/Rongmario/Prompt/commit/1fdcf2e5a479dbe5fe6dd07a006885f9b71ce93f)]*
- **kinetics**: Port the hand crank and valve handles *[commit by [@Rongmario](https://github.com/Rongmario) in [7d10ac2](https://github.com/Rongmario/Prompt/commit/7d10ac2d17a5b3b2aef041f603da1e78a3f9946f)]*
- **kinetics**: Port the large water wheel and windmill sails *[commit by [@Rongmario](https://github.com/Rongmario) in [65c104f](https://github.com/Rongmario/Prompt/commit/65c104fa16246ce8545461cf333482ee2813135d)]*
- **kinetics**: Port the water wheel *[commit by [@Rongmario](https://github.com/Rongmario) in [d378f20](https://github.com/Rongmario/Prompt/commit/d378f20ef394cc2df89ba41846abfa4cfcc66275)]*
- **kinetics**: Draw belts, their scrolling surface and carried items *[commit by [@Rongmario](https://github.com/Rongmario) in [06bfb61](https://github.com/Rongmario/Prompt/commit/06bfb61bc191827ccfab1069dcb9dd7189dc4dde)]*
- **kinetics**: Port belts, their runs and item transport *[commit by [@Rongmario](https://github.com/Rongmario) in [b1d821b](https://github.com/Rongmario/Prompt/commit/b1d821b0653261efa0dbeaeea7f12a807aa94267)]*
- **kinetics**: Port chain drives and the chain gearshift *[commit by [@Rongmario](https://github.com/Rongmario) in [7801bf4](https://github.com/Rongmario/Prompt/commit/7801bf44a2a7a717b43393acac14ece476fce2af)]*
- **kinetics**: Port encased shafts, encased cogwheels and casings *[commit by [@Rongmario](https://github.com/Rongmario) in [d9cc362](https://github.com/Rongmario/Prompt/commit/d9cc36210ae35c17a25a321937e5190763de5d38)]*
- **kinetics**: Port relays, the gearbox and split shafts *[commit by [@Rongmario](https://github.com/Rongmario) in [9cd11b3](https://github.com/Rongmario/Prompt/commit/9cd11b3511c815b9823d605dae10c2fea90e80ac)]*
- **kinetics**: Port the rotation network *[commit by [@Rongmario](https://github.com/Rongmario) in [ac32e70](https://github.com/Rongmario/Prompt/commit/ac32e7073e3b99afe3fc893ae244bc3aa35928a9)]*
- Boot the client with a real Create block rendering from Create's assets *[commit by [@Rongmario](https://github.com/Rongmario) in [e947bb1](https://github.com/Rongmario/Prompt/commit/e947bb1b35307b7ef6fe2f764fddc71a8bd2985d)]*
- **backport**: Add the Registrate-shaped registry DSL *[commit by [@Rongmario](https://github.com/Rongmario) in [5fc961d](https://github.com/Rongmario/Prompt/commit/5fc961da836df66907d7c1012f6e8a057cd6a871)]*
- **backport**: Add the modern render primitives *[commit by [@Rongmario](https://github.com/Rongmario) in [3516e88](https://github.com/Rongmario/Prompt/commit/3516e88c8293d768f0a5c806b6c622f79f3dd571)]*
- **backport**: Add VoxelShape and the boolean operations *[commit by [@Rongmario](https://github.com/Rongmario) in [e853a74](https://github.com/Rongmario/Prompt/commit/e853a74e75b0f650082d9a48a9f818d4f4137ac2)]*
- **backport**: Add text components, Holder and ResourceKey *[commit by [@Rongmario](https://github.com/Rongmario) in [4434f01](https://github.com/Rongmario/Prompt/commit/4434f01d41065abbba6e007c1898a5d75811ce3b)]*
- **backport**: Add the codecs modern Minecraft hangs off its own types *[commit by [@Rongmario](https://github.com/Rongmario) in [2f56d21](https://github.com/Rongmario/Prompt/commit/2f56d21fcdebaf75fc1fbf2812cd759e34647b82)]*
- **backport**: Add data components over item stack NBT *[commit by [@Rongmario](https://github.com/Rongmario) in [b43e4a0](https://github.com/Rongmario/Prompt/commit/b43e4a06813491cbb72f9da32b929659f8f6d33f)]*
- **backport**: Add StreamCodec and ByteBufCodecs *[commit by [@Rongmario](https://github.com/Rongmario) in [e7a55e3](https://github.com/Rongmario/Prompt/commit/e7a55e367543049644bfeecbcb2755ea4fdae80f)]*
- **backport**: Add DataFixerUpper and NbtOps *[commit by [@Rongmario](https://github.com/Rongmario) in [20f85f2](https://github.com/Rongmario/Prompt/commit/20f85f22617512486d9ac1cf25566b281205f471)]*

### Bug Fix

- **assets**: Fetch the missing item OBJs and basin canal, and resolve particle textures *[commit by [@Rongmario](https://github.com/Rongmario) in [1957e53](https://github.com/Rongmario/Prompt/commit/1957e533a64d73e2a551a1c130fcf4b8e20496fd)]*
- **assets**: Fetch the reserved link and nixie tube models *[commit by [@Rongmario](https://github.com/Rongmario) in [24ed9a4](https://github.com/Rongmario/Prompt/commit/24ed9a4dfa32643d4d2df6d977ad5b8803448a48)]*
- **backport**: Point the LightProbe javadoc at BAKED *[commit by [@Rongmario](https://github.com/Rongmario) in [07d488a](https://github.com/Rongmario/Prompt/commit/07d488aaf1648d18dd73b1358f647f7f0b33d0a9)]*
- Close the Tier 1 item and fluid losses *[commit by [@Rongmario](https://github.com/Rongmario) in [4cf3191](https://github.com/Rongmario/Prompt/commit/4cf31912f9e850a4665fd5d6b89faea46ac46b01)]*
- **blocks**: Stop clear pixels drawing black *[commit by [@Rongmario](https://github.com/Rongmario) in [cfd1b22](https://github.com/Rongmario/Prompt/commit/cfd1b22b8d9299c8bbe37424dd889f64f5c69a39)]*
- **blocks**: Draw the floor under the smart fluid pipe *[commit by [@Rongmario](https://github.com/Rongmario) in [3fe0fb0](https://github.com/Rongmario/Prompt/commit/3fe0fb08a33ceefbfcd402a4e1384b8535fea8c3)]*
- **client**: Draw item icons from Create's own item models *[commit by [@Rongmario](https://github.com/Rongmario) in [c0af6b2](https://github.com/Rongmario/Prompt/commit/c0af6b28a0f00bfc47d8f63dba32133f73c6eebe)]*
- **lang**: Stop item, wall and door names ending in .name *[commit by [@Rongmario](https://github.com/Rongmario) in [d3dfde5](https://github.com/Rongmario/Prompt/commit/d3dfde5d11f368d538dd1b4cc3380196e87999bb)]*
- **client**: Give six blocks and two items their own particles *[commit by [@Rongmario](https://github.com/Rongmario) in [d7d127a](https://github.com/Rongmario/Prompt/commit/d7d127acb053fd21afff8a4b729922c8c8d0f60b)]*
- **client**: Put the missing blocks in the creative tab *[commit by [@Rongmario](https://github.com/Rongmario) in [3881bdd](https://github.com/Rongmario/Prompt/commit/3881bdd432a37a2a23ad9bb6227882c9b54a16d2)]*
- **assets**: Fetch the parent model several machines name *[commit by [@Rongmario](https://github.com/Rongmario) in [e15ee0a](https://github.com/Rongmario/Prompt/commit/e15ee0a3efa7a71db7705483583f24e0f55d97eb)]*
- **client**: Stop the false model errors in the log *[commit by [@Rongmario](https://github.com/Rongmario) in [5bf6c5c](https://github.com/Rongmario/Prompt/commit/5bf6c5c106587cb229a2a3b06103998b859b7593)]*
- **assets**: Fetch the textures and models that showed as missing *[commit by [@Rongmario](https://github.com/Rongmario) in [feb65d8](https://github.com/Rongmario/Prompt/commit/feb65d8ac15349185c5c11f4a1d8f5c9e1747e9e)]*
- **pulley**: Draw the rope coil from its own scroll sheet *[commit by [@Rongmario](https://github.com/Rongmario) in [8b5dabd](https://github.com/Rongmario/Prompt/commit/8b5dabd4a24d0165e9cfccd94481ee490587f54d)]*
- **palettes**: Lay rose quartz blocks down with the upright model *[commit by [@Rongmario](https://github.com/Rongmario) in [b78ed82](https://github.com/Rongmario/Prompt/commit/b78ed823c1c3f9b52696a36a6cdb2bee0a01c162)]*
- **palettes**: List each stone wall once in the creative tab *[commit by [@Rongmario](https://github.com/Rongmario) in [9d6e321](https://github.com/Rongmario/Prompt/commit/9d6e3216f0fee16a9e4adf251225c0ff8eefe079)]*
- **assets**: Fetch the cuckoo clock's log textures *[commit by [@Rongmario](https://github.com/Rongmario) in [127bd65](https://github.com/Rongmario/Prompt/commit/127bd6556c37b8ee89c817b134e6245804b2a589)]*
- **arm**: Hang each segment from its joint *[commit by [@Rongmario](https://github.com/Rongmario) in [3b967fe](https://github.com/Rongmario/Prompt/commit/3b967fed51f9540f83d294a2bebcaacce99d2753)]*
- **gauge**: Match Create's dial, faces, placement and comparator output *[commit by [@Rongmario](https://github.com/Rongmario) in [ec0a1cf](https://github.com/Rongmario/Prompt/commit/ec0a1cf61c0ec64a173d0e656a62fc64e673d39d)]*
- **processing**: Prefer the fullest basin recipe and give containers back *[commit by [@Rongmario](https://github.com/Rongmario) in [242c68f](https://github.com/Rongmario/Prompt/commit/242c68f2af4ebc68d4b55e1c5a7d9950a09e16d5)]*
- **contraption**: Stop a deployer's hand going back to an older copy *[commit by [@Rongmario](https://github.com/Rongmario) in [a1f1c99](https://github.com/Rongmario/Prompt/commit/a1f1c99a5940853129a9ead5fb397c82fab9f4d8)]*
- **contraptions**: Play the disassembly sound wherever a structure comes apart *[commit by [@Rongmario](https://github.com/Rongmario) in [6b1a0a2](https://github.com/Rongmario/Prompt/commit/6b1a0a21cd8fe4fee2c88960ce549c67606a1b79)]*
- **contraptions**: Ignore structures that are already gone when one looks ahead *[commit by [@Rongmario](https://github.com/Rongmario) in [c8d1921](https://github.com/Rongmario/Prompt/commit/c8d19213ab64c3ad9082d7a9c51ec0abaab8340b)]*
- **contraptions**: Keep entities out of walls when a structure pushes them *[commit by [@Rongmario](https://github.com/Rongmario) in [983db70](https://github.com/Rongmario/Prompt/commit/983db70e07cee840ff8048c076b720310b33722b)]*
- **contraptions**: Match Create's movement checks and carry a running windmill *[commit by [@Rongmario](https://github.com/Rongmario) in [9b32c0f](https://github.com/Rongmario/Prompt/commit/9b32c0f3fd9ea8190d3081987a132903038324f8)]*
- **gui**: Play the scroll click at Create's volume *[commit by [@Rongmario](https://github.com/Rongmario) in [981446f](https://github.com/Rongmario/Prompt/commit/981446ff30334d5459ed7c58478834b647e70a2b)]*
- **config**: Hold the speed controller, gauge and lifted tanks to the settings *[commit by [@Rongmario](https://github.com/Rongmario) in [0741a0d](https://github.com/Rongmario/Prompt/commit/0741a0d893f1ed9d535f50899b4e7be89cc59f84)]*
- **trains**: Tell a train's owner what is wrong in words, and take schedules by a click *[commit by [@Rongmario](https://github.com/Rongmario) in [a4b7115](https://github.com/Rongmario/Prompt/commit/a4b711569e43e952cafbb24ffc1239c2a4e8673e)]*
- **kinetics**: Give Create's damage its death messages *[commit by [@Rongmario](https://github.com/Rongmario) in [95d6e36](https://github.com/Rongmario/Prompt/commit/95d6e368ae0d1440c2397faddef59e7f7d43d7e6)]*
- **blocks**: Drop every axe block to a bare hand and keep old lit burner items *[commit by [@Rongmario](https://github.com/Rongmario) in [a994ea8](https://github.com/Rongmario/Prompt/commit/a994ea8b886ae60abab94cee14f184011501428f)]*
- **contraptions**: Keep doors and beds whole beside dust, levers and links *[commit by [@Rongmario](https://github.com/Rongmario) in [17d27f4](https://github.com/Rongmario/Prompt/commit/17d27f4f4bdb73a82f255eb04ffedb7bfc90fb42)]*
- **contraptions**: Tick structures and coupled carts on the client, so they carry players *[commit by [@Rongmario](https://github.com/Rongmario) in [1408007](https://github.com/Rongmario/Prompt/commit/140800714ceb86d3e9728faab6092b5b52d2725d)]*
- **kinetics**: Clear cracks and elevator floors when a chunk unloads *[commit by [@Rongmario](https://github.com/Rongmario) in [c406150](https://github.com/Rongmario/Prompt/commit/c406150ea22ce222d8a481cc3bf110dd1332996c)]*
- **fluids**: Join pipes to a pump's two ends only and draw their arms *[commit by [@Rongmario](https://github.com/Rongmario) in [7dbee08](https://github.com/Rongmario/Prompt/commit/7dbee0882ea35ac10866db22e96b7552ad1967d2)]*
- **kinetics**: Start a creative motor at sixteen *[commit by [@Rongmario](https://github.com/Rongmario) in [7117f9d](https://github.com/Rongmario/Prompt/commit/7117f9d602e64a5cc7d9297f7f32e75d5bc4d561)]*
- **crafter**: Give back an ingredient by hand and ignore empty edges *[commit by [@Rongmario](https://github.com/Rongmario) in [bcba1af](https://github.com/Rongmario/Prompt/commit/bcba1afdf315fd2c834111eaae2f78fa20184e00)]*
- **kinetics**: Rest the steam engine's box on the tank *[commit by [@Rongmario](https://github.com/Rongmario) in [837d12b](https://github.com/Rongmario/Prompt/commit/837d12b006193d17c2ee78f70d1a68aa0bb6da45)]*
- **placard**: Pick a placard up with a sneaking wrench *[commit by [@Rongmario](https://github.com/Rongmario) in [8f0eaba](https://github.com/Rongmario/Prompt/commit/8f0eaba7693271da492dbc7a87799301ef098d70)]*
- **copycat**: Draw the bare step inside its box *[commit by [@Rongmario](https://github.com/Rongmario) in [19add4a](https://github.com/Rongmario/Prompt/commit/19add4a4c836112e305820b803da63d9cd1bbea8)]*
- **burner**: Match Create's box and leave the lit burner without an item *[commit by [@Rongmario](https://github.com/Rongmario) in [c8b0cb3](https://github.com/Rongmario/Prompt/commit/c8b0cb34370d5e9851683d80ea251206ac96b425)]*
- **fluids**: Fill a bucket with honey or chocolate from a tank, a basin or a spout *[commit by [@Rongmario](https://github.com/Rongmario) in [a2eab34](https://github.com/Rongmario/Prompt/commit/a2eab348c0c96b41257d1c7c6bf0fddfcf3bbe22)]*
- **fluids**: Turn lava to limestone beside honey and to scoria beside chocolate *[commit by [@Rongmario](https://github.com/Rongmario) in [3b88d47](https://github.com/Rongmario/Prompt/commit/3b88d4740dc2a4639cf90be49bfc7457fccd1896)]*
- **fan**: Blast through a fed blaze burner *[commit by [@Rongmario](https://github.com/Rongmario) in [a7bd37d](https://github.com/Rongmario/Prompt/commit/a7bd37d3221eb32481e0ec12f8e8da7a046b0366)]*
- **fluids**: Split what a tank column holds when one of its tanks breaks *[commit by [@Rongmario](https://github.com/Rongmario) in [2fd2316](https://github.com/Rongmario/Prompt/commit/2fd23169a9c7ca33b08aba00c6e94250d91ec338)]*
- **redstone**: Drop the nixie tube's shadow on the right side *[commit by [@Rongmario](https://github.com/Rongmario) in [d3b0d83](https://github.com/Rongmario/Prompt/commit/d3b0d83936e533d4fc3493245062673b033c3fc1)]*
- **redstone**: Give the brass diodes Create's two tick delay *[commit by [@Rongmario](https://github.com/Rongmario) in [0fdbec6](https://github.com/Rongmario/Prompt/commit/0fdbec600d709c28955c736ab2d9d2db11cf5d25)]*
- **redstone**: Tune a link by the slot clicked and power past its support *[commit by [@Rongmario](https://github.com/Rongmario) in [aebc0ac](https://github.com/Rongmario/Prompt/commit/aebc0ac089a19fa2947d09c102deab34ab272080)]*
- **toolbox**: Break by hand and fill a whole compartment by clicking *[commit by [@Rongmario](https://github.com/Rongmario) in [4453ce2](https://github.com/Rongmario/Prompt/commit/4453ce22b035ded7552175047b4026f439b56218)]*
- **belts**: Lay a belt between upright shafts on its side all the way along *[commit by [@Rongmario](https://github.com/Rongmario) in [cf06bad](https://github.com/Rongmario/Prompt/commit/cf06bad7cfe8b4d64235a894e9c74906bed54d41)]*
- **trains**: Read a stop's filter with the shared glob *[commit by [@Rongmario](https://github.com/Rongmario) in [034d498](https://github.com/Rongmario/Prompt/commit/034d4982b645e75b9e7d5637468ffd0a347b860b)]*
- **trains**: Refresh routes, waits and penalties the way Create does *[commit by [@Rongmario](https://github.com/Rongmario) in [f047df3](https://github.com/Rongmario/Prompt/commit/f047df3fc9ad2ca8bb3843a44cd71b987881274c)]*
- **trains**: Keep a station's train, observers, schedule and direction right *[commit by [@Rongmario](https://github.com/Rongmario) in [14dca17](https://github.com/Rongmario/Prompt/commit/14dca17000072e7466ecb9f0c1b835f5ef31d3bd)]*
- **trains**: Run each train in its own dimension and hit wrecks and carriage gaps *[commit by [@Rongmario](https://github.com/Rongmario) in [51106cf](https://github.com/Rongmario/Prompt/commit/51106cf07e996a48e472b1aeb417fd29724e648d)]*
- **trains**: Stop the train while a carriage is stalled *[commit by [@Rongmario](https://github.com/Rongmario) in [c1b2fd3](https://github.com/Rongmario/Prompt/commit/c1b2fd35959b72efe7000aa95e28c2ff6820c5fb)]*
- **trains**: Keep carriages out of the chunk save *[commit by [@Rongmario](https://github.com/Rongmario) in [237153c](https://github.com/Rongmario/Prompt/commit/237153c264c492078b1a90ad1c3ebb088139dc86)]*
- **trains**: Move trains and edge points along when the track graph changes *[commit by [@Rongmario](https://github.com/Rongmario) in [edd1c1f](https://github.com/Rongmario/Prompt/commit/edd1c1f93788ded6d47874d367b0d83e0459b681)]*
- **carts**: Let the symmetry wand copy an assembler again *[commit by [@Rongmario](https://github.com/Rongmario) in [b8ef30a](https://github.com/Rongmario/Prompt/commit/b8ef30ae5dc6cc7a0802cefb50c273ca01d59f37)]*
- **contraptions**: Find clicked structures in the client's own world *[commit by [@Rongmario](https://github.com/Rongmario) in [ed84294](https://github.com/Rongmario/Prompt/commit/ed842940fbc7d558f7e3bdaab3a3f0af75999399)]*
- **contraptions**: Bring ropes, piston runs and gantries along and treat what hangs off a wall as brittle *[commit by [@Rongmario](https://github.com/Rongmario) in [6e71760](https://github.com/Rongmario/Prompt/commit/6e7176025ee060879d3bad98b4cfbbd3c9f3bd9e)]*
- **piston**: Pick up what stops an extending piston and push on *[commit by [@Rongmario](https://github.com/Rongmario) in [555f1d0](https://github.com/Rongmario/Prompt/commit/555f1d081d592cdf3d8a209fa8ba0e4d7fd1f00e)]*
- **seat**: Swap a mob for the player, take dye, seat the leashed mob and set riders on the cushion *[commit by [@Rongmario](https://github.com/Rongmario) in [f1cba0f](https://github.com/Rongmario/Prompt/commit/f1cba0fcdc027ad6d1adbeb49eb864c100e3f073)]*
- **plough**: Till the ground, spare crops, throw entities and only work forwards *[commit by [@Rongmario](https://github.com/Rongmario) in [a0f24f9](https://github.com/Rongmario/Prompt/commit/a0f24f9709cfabb92868687a7a37360d20b9c066)]*
- **harvester**: Replant with a seed out of the drops, shear leaves and leave fire alone *[commit by [@Rongmario](https://github.com/Rongmario) in [a634d61](https://github.com/Rongmario/Prompt/commit/a634d61084827b51aff406d255916ef184765362)]*
- **contraptions**: Route a click on a structure once, with any item, and keep it from the world behind *[commit by [@Rongmario](https://github.com/Rongmario) in [9c98a70](https://github.com/Rongmario/Prompt/commit/9c98a7077358e264d7ab46d64628682f1e667c93)]*
- **carts**: Let the assembler replace a straight rail and block everything but carts *[commit by [@Rongmario](https://github.com/Rongmario) in [92a0833](https://github.com/Rongmario/Prompt/commit/92a0833134c61e13a1f2194188c6e107c6237a7f)]*
- **carts**: Release coupled carts together, keep rideable carts on idle activator rails and split spanning structures only on two assemblers *[commit by [@Rongmario](https://github.com/Rongmario) in [8e0bef8](https://github.com/Rongmario/Prompt/commit/8e0bef8e1ad9dfdfe90086dc19c2b3f17809f4ca)]*
- **decoration**: Load older copycats and placards, tell podzol from dirt, and let a deployer finish mining *[commit by [@Rongmario](https://github.com/Rongmario) in [dc1ce77](https://github.com/Rongmario/Prompt/commit/dc1ce77bb320ea42a4358212e51ba56ccc6df9ce)]*
- **fluids**: Let other mods refuse a scoop first *[commit by [@Rongmario](https://github.com/Rongmario) in [f048e10](https://github.com/Rongmario/Prompt/commit/f048e10b5b636f9d479e9f4e125858f778cb8e11)]*
- **burner**: Heat basins and engines while the burner fades *[commit by [@Rongmario](https://github.com/Rongmario) in [0371561](https://github.com/Rongmario/Prompt/commit/037156143c0cd938f4f6ced8c4cf812f52a09b62)]*
- **contraptions**: Let a running bearing be broken *[commit by [@Rongmario](https://github.com/Rongmario) in [1c3dd29](https://github.com/Rongmario/Prompt/commit/1c3dd2977c17dedb4b17a134434e57e523dbc969)]*
- **equipment**: Set no item cooldown on a deployer's player *[commit by [@Rongmario](https://github.com/Rongmario) in [235f921](https://github.com/Rongmario/Prompt/commit/235f92190511aa3d0f4273bf66dfc3fe9a478d8a)]*
- **copycat**: Dress, turn and strip copycats as Create does and take on the worn block's properties *[commit by [@Rongmario](https://github.com/Rongmario) in [95d2dc0](https://github.com/Rongmario/Prompt/commit/95d2dc091765ad93f4203f92b67d5e01e76fee24)]*
- **placard**: Make a placard a lock that its own item or filter opens *[commit by [@Rongmario](https://github.com/Rongmario) in [e1e43c4](https://github.com/Rongmario/Prompt/commit/e1e43c4d57f96896024cd08d2fdb09c7dd738bbb)]*
- **palettes**: Open metal doors and trapdoors by hand and pick the right door *[commit by [@Rongmario](https://github.com/Rongmario) in [86ab2b7](https://github.com/Rongmario/Prompt/commit/86ab2b71374c4e1c21359076c76755f83444954b)]*
- **palettes**: Turn two palette or copper slabs into a double slab *[commit by [@Rongmario](https://github.com/Rongmario) in [9f2e366](https://github.com/Rongmario/Prompt/commit/9f2e36680195825ee4457b2bce2eecb3058b9de1)]*
- **fluids**: Give the valve's shaft its own axis and open it once the pointer arrives *[commit by [@Rongmario](https://github.com/Rongmario) in [d442f98](https://github.com/Rongmario/Prompt/commit/d442f9881223ff7bbabfcd6f0ea7922083a7de16)]*
- **fluids**: Merge the tanks above into one placed under them *[commit by [@Rongmario](https://github.com/Rongmario) in [e5d79c6](https://github.com/Rongmario/Prompt/commit/e5d79c66d9ca7037bfb5db3f7e0146b34a92edd2)]*
- **basin**: Survive being placed and wake the machine above when a tank drains *[commit by [@Rongmario](https://github.com/Rongmario) in [9377291](https://github.com/Rongmario/Prompt/commit/937729102dc09c02d2acc869cb068894339406e6)]*
- **fluids**: Pour and scoop honey and chocolate with their own buckets *[commit by [@Rongmario](https://github.com/Rongmario) in [8f20697](https://github.com/Rongmario/Prompt/commit/8f2069782677f557f8bcc6bdadd3dd1de6616204)]*
- **burner**: Follow Create's fuel rules, catch blazes and keep the lit burner lit *[commit by [@Rongmario](https://github.com/Rongmario) in [83e8db7](https://github.com/Rongmario/Prompt/commit/83e8db76c93ce8c8661b8abb46b339765592707f)]*
- **contraptions**: Stop a fast piston or pulley right against what it hits *[commit by [@Rongmario](https://github.com/Rongmario) in [dea29fa](https://github.com/Rongmario/Prompt/commit/dea29fab18b792829d4764449e4a5c37b0c3bab6)]*
- **contraptions**: Lower a platform right under a pulley and raise it from where it hangs *[commit by [@Rongmario](https://github.com/Rongmario) in [bbb68e4](https://github.com/Rongmario/Prompt/commit/bbb68e40e3b0064296ce4fc2be96cc49db53ebc0)]*
- **contraptions**: Let a piston set off, come home and keep its poles *[commit by [@Rongmario](https://github.com/Rongmario) in [d033200](https://github.com/Rongmario/Prompt/commit/d0332004209ca3a5d90ccf89468899941f0a0b41)]*
- **contraptions**: Carry attached blocks, turn facings, keep crowded fluid, and let claims refuse the wand *[commit by [@Rongmario](https://github.com/Rongmario) in [8147255](https://github.com/Rongmario/Prompt/commit/81472555d7ceb4ca9cc38769015efd034933fc12)]*
- **redstone**: Keep a held controller key transmitting *[commit by [@Rongmario](https://github.com/Rongmario) in [24fd53c](https://github.com/Rongmario/Prompt/commit/24fd53c80db117a0554a92f673193a6e3970a6bc)]*
- **redstone**: Keep a lamp cluster's reach, power and wrench use as Create has them *[commit by [@Rongmario](https://github.com/Rongmario) in [77d5bc6](https://github.com/Rongmario/Prompt/commit/77d5bc645802a1a2a166d757a31e3158ab3f924b)]*
- **redstone**: Drop links and levers with their support and fit boxes to the attached face *[commit by [@Rongmario](https://github.com/Rongmario) in [2f77c08](https://github.com/Rongmario/Prompt/commit/2f77c0859897a84f95ef141edf78697b93b1d076)]*
- **redstone**: Spread controller rail power along the run and let the wrench turn it *[commit by [@Rongmario](https://github.com/Rongmario) in [7964fea](https://github.com/Rongmario/Prompt/commit/7964feadb93e29bc9e684dbe6ac2ffadad8fde1a)]*
- **redstone**: Read power when a nixie tube is placed and turn its row to the placer *[commit by [@Rongmario](https://github.com/Rongmario) in [ebc28aa](https://github.com/Rongmario/Prompt/commit/ebc28aa77eda77b847fb8b361e2d039ae52b3d9f)]*
- **redstone**: Count items and spawners through the content observer *[commit by [@Rongmario](https://github.com/Rongmario) in [9e6162f](https://github.com/Rongmario/Prompt/commit/9e6162f2695de59fb75274d554fbbca5d5cb208e)]*
- **redstone**: Refresh display links from the block they sit on *[commit by [@Rongmario](https://github.com/Rongmario) in [ea15d32](https://github.com/Rongmario/Prompt/commit/ea15d32b18d9b165fbf188ec9067a0294765aeb1)]*
- **redstone**: Read diodes from their input face and let the last edge win on the latch *[commit by [@Rongmario](https://github.com/Rongmario) in [18412b5](https://github.com/Rongmario/Prompt/commit/18412b538e4fc6acf575d7e75a1f31f52b4899e2)]*
- **equipment**: Lay blueprints on floors and ceilings *[commit by [@Rongmario](https://github.com/Rongmario) in [4307e85](https://github.com/Rongmario/Prompt/commit/4307e8555081633c333b9c10a5836cc231687bcf)]*
- **equipment**: Match how far and where sand paper picks an item up *[commit by [@Rongmario](https://github.com/Rongmario) in [9e2d358](https://github.com/Rongmario/Prompt/commit/9e2d3580e5890edc70f555ae2d0c95fef306623f)]*
- **equipment**: Match Create's bell hits, support, outline and recharge *[commit by [@Rongmario](https://github.com/Rongmario) in [9417981](https://github.com/Rongmario/Prompt/commit/9417981a0ed98bd1a5d1feb54980ec6119693818)]*
- **equipment**: Match Create's clipboard support, pickup, edits and material *[commit by [@Rongmario](https://github.com/Rongmario) in [c8a2420](https://github.com/Rongmario/Prompt/commit/c8a2420e4b6d9cc455b23bbe765a90fd18c76279)]*
- **equipment**: Keep toolbox loans off players who left and follow Create's loan rules *[commit by [@Rongmario](https://github.com/Rongmario) in [6b3275d](https://github.com/Rongmario/Prompt/commit/6b3275dcb335de98cd4ac2433441439ab25b2e73)]*
- **equipment**: Make mirrored blocks cost items and follow Create's wand rules *[commit by [@Rongmario](https://github.com/Rongmario) in [2e89744](https://github.com/Rongmario/Prompt/commit/2e897449453d748bc818af15ae8d0914ebd9170b)]*
- **contraptions**: Keep vaults and tank columns whole when lifted and turned *[commit by [@Rongmario](https://github.com/Rongmario) in [491629e](https://github.com/Rongmario/Prompt/commit/491629e1f312b8c1616dd5661b9d73b783aa70c6)]*
- **contraptions**: Land bells after what holds them, and turn them with it *[commit by [@Rongmario](https://github.com/Rongmario) in [06cc397](https://github.com/Rongmario/Prompt/commit/06cc397542c5a6cbd4b91adf6314d675d4848a39)]*
- **kinetics**: Turn a belt run with the structure that carries it *[commit by [@Rongmario](https://github.com/Rongmario) in [e637c55](https://github.com/Rongmario/Prompt/commit/e637c55a61cebb0ee7d6e11445407b214a207b65)]*
- **contraptions**: Pour a landed tank's fluid into the column it is part of now *[commit by [@Rongmario](https://github.com/Rongmario) in [db7c6e0](https://github.com/Rongmario/Prompt/commit/db7c6e08b87cb7015a0b9529af2d00e711d2cc48)]*
- **equipment**: Match blueprint ingredients through the new filter reader *[commit by [@Rongmario](https://github.com/Rongmario) in [bf9d555](https://github.com/Rongmario/Prompt/commit/bf9d555b61beb0c129cbad4021415468dda50729)]*
- **equipment**: Toolbox loans follow the player's slot, range and held stack *[commit by [@Rongmario](https://github.com/Rongmario) in [d189666](https://github.com/Rongmario/Prompt/commit/d189666c4d85e0533374753d8477aaaee390dac9)]*
- **equipment**: Sand paper hands an unfinished item back *[commit by [@Rongmario](https://github.com/Rongmario) in [422aa1c](https://github.com/Rongmario/Prompt/commit/422aa1cd8c7b09a19d0cbb61b95a261e90f163a0)]*
- **equipment**: The symmetry wand respects other blocks, claims and metadata *[commit by [@Rongmario](https://github.com/Rongmario) in [19245f3](https://github.com/Rongmario/Prompt/commit/19245f36df1772d8bc266c681531c456a99730b8)]*
- **equipment**: Bells ring on a rising signal or a proper hit, and need a support *[commit by [@Rongmario](https://github.com/Rongmario) in [c8374c0](https://github.com/Rongmario/Prompt/commit/c8374c071f5ca8cd1552e5d35d82ecfce3af30e7)]*
- **equipment**: Clipboards keep their pages when dropped, and edits carry pages alone *[commit by [@Rongmario](https://github.com/Rongmario) in [ebc21fe](https://github.com/Rongmario/Prompt/commit/ebc21fe52e1e9c8cce56668e3b69f33ef275efb2)]*
- **equipment**: Blueprints take all their ingredients or none, and reach the client *[commit by [@Rongmario](https://github.com/Rongmario) in [3178c33](https://github.com/Rongmario/Prompt/commit/3178c33d0cb664fd6e0f1f420b13dd2c4eb593f4)]*
- **equipment**: Diving gear needs a tank with air, and backtanks can be placed and filled *[commit by [@Rongmario](https://github.com/Rongmario) in [2e31a59](https://github.com/Rongmario/Prompt/commit/2e31a5931830f28c556dbd6ef5352f3e09198986)]*
- **redstone**: Respect item metadata in observers and link frequencies, and reach 256 blocks *[commit by [@Rongmario](https://github.com/Rongmario) in [d9b435c](https://github.com/Rongmario/Prompt/commit/d9b435cc58a0a0a86a3e9abd9f40562a972dae4e)]*
- **logistics**: Set a brass belt funnel's filter by clicking it *[commit by [@Rongmario](https://github.com/Rongmario) in [7dbf3d7](https://github.com/Rongmario/Prompt/commit/7dbf3d72e69fccf903dcb2bf86fa767639d984d3)]*
- **logistics**: Match filters as Create does and close their duplication paths *[commit by [@Rongmario](https://github.com/Rongmario) in [f73fb91](https://github.com/Rongmario/Prompt/commit/f73fb919bf3a6c5af81e8b226195643f68886562)]*
- **contraptions**: Carry a whole belt run without breaking it *[commit by [@Rongmario](https://github.com/Rongmario) in [923bef0](https://github.com/Rongmario/Prompt/commit/923bef062f29cfad563f9242215296f1c68828a4)]*
- **contraptions**: Slim the spawn payload and limit it and the cart item *[commit by [@Rongmario](https://github.com/Rongmario) in [0db4c86](https://github.com/Rongmario/Prompt/commit/0db4c860cd97ec165e7a296e4a576769ef94ccc4)]*
- **contraptions**: Mount each block's own storage once *[commit by [@Rongmario](https://github.com/Rongmario) in [40353c5](https://github.com/Rongmario/Prompt/commit/40353c504f4dc206c66d54be9cb29a00c1e08626)]*
- **contraptions**: Seat every stabilized structure at its bearing and stall with it *[commit by [@Rongmario](https://github.com/Rongmario) in [a93d6c4](https://github.com/Rongmario/Prompt/commit/a93d6c40e485b106783f9fa8073fac0486b19b7f)]*
- **contraptions**: Save and sync the assembled bounds *[commit by [@Rongmario](https://github.com/Rongmario) in [d8c6d02](https://github.com/Rongmario/Prompt/commit/d8c6d0288d9a9e953679c8f3b58547af03dd5a34)]*
- **kinetics**: Older arm and motor saves, dead engines and blind target scans *[commit by [@Rongmario](https://github.com/Rongmario) in [ab57ec1](https://github.com/Rongmario/Prompt/commit/ab57ec14d9f8a07b4e6b816e252987924a989536)]*
- **config**: Match Create's default speeds, ranges and lengths *[commit by [@Rongmario](https://github.com/Rongmario) in [bbede6c](https://github.com/Rongmario/Prompt/commit/bbede6c4d17430eaca4ee3d83595553ef6f5839c)]*
- **logistics**: Draw a wheel's chains while the wheel is off screen *[commit by [@Rongmario](https://github.com/Rongmario) in [a599dbe](https://github.com/Rongmario/Prompt/commit/a599dbe0e43be6c5ab63b9cef49d2a7a3bdde841)]*
- **client**: Load Create's language files *[commit by [@Rongmario](https://github.com/Rongmario) in [2936c46](https://github.com/Rongmario/Prompt/commit/2936c4616dcf5750eb54e2ee75b0c544ec7caa66)]*
- **client**: Draw solid block entity geometry before water and glass *[commit by [@Rongmario](https://github.com/Rongmario) in [0f0238a](https://github.com/Rongmario/Prompt/commit/0f0238a0c7dac5adf589f09cee2440c4cc7fa822)]*
- **client**: Run looping animations off a client clock *[commit by [@Rongmario](https://github.com/Rongmario) in [4b624ba](https://github.com/Rongmario/Prompt/commit/4b624baa4bfd75164ba3d069db9c37a43e3ac318)]*
- **render**: Shade partial models by the way their faces point *[commit by [@Rongmario](https://github.com/Rongmario) in [0840776](https://github.com/Rongmario/Prompt/commit/0840776f61e3dc77160cc88d5d5b8411a680d82b)]*
- **logistics**: Count what leaves a slot before taking it *[commit by [@Rongmario](https://github.com/Rongmario) in [2ad7d81](https://github.com/Rongmario/Prompt/commit/2ad7d81475ceb398219f4a909b1f7c28bf175ca9)]*
- **kinetics**: Sideways gearboxes drop, pick and place as the vertical item *[commit by [@Rongmario](https://github.com/Rongmario) in [2222011](https://github.com/Rongmario/Prompt/commit/22220119b2f9c99ac40050fd9237c0e3484232f5)]*
- **kinetics**: Large water wheels are only placed where they fit *[commit by [@Rongmario](https://github.com/Rongmario) in [ce7231e](https://github.com/Rongmario/Prompt/commit/ce7231e094c6a7114b78409f77fffd7608fa01df)]*
- **kinetics**: Broken belts drop their items and connector *[commit by [@Rongmario](https://github.com/Rongmario) in [1fcacfe](https://github.com/Rongmario/Prompt/commit/1fcacfed7bd5efd01ce7a7e782d66fed173d5cdf)]*
- **kinetics**: Crushers merge their results before filling slots *[commit by [@Rongmario](https://github.com/Rongmario) in [fb12de7](https://github.com/Rongmario/Prompt/commit/fb12de7bf93eb2441450dc23dbf7a16a0eb643a1)]*
- **kinetics**: Fans process the whole stack, up to the end of the stream *[commit by [@Rongmario](https://github.com/Rongmario) in [e0927c8](https://github.com/Rongmario/Prompt/commit/e0927c8646c709a8f18ff1876b1c639201433773)]*
- **kinetics**: Crafters read their grid upright, return containers and refuse items mid-craft *[commit by [@Rongmario](https://github.com/Rongmario) in [07e11ec](https://github.com/Rongmario/Prompt/commit/07e11ece20c18265070a0cfc667b06cd6c1d9f98)]*
- **logistics**: Extract one stack at most, and test the amount taken *[commit by [@Rongmario](https://github.com/Rongmario) in [4ef0381](https://github.com/Rongmario/Prompt/commit/4ef038155942f9fe6bb2c7f38e87caa98da5de09)]*
- **kinetics**: Arm range, redstone lock and targets that move with the arm *[commit by [@Rongmario](https://github.com/Rongmario) in [1b170b9](https://github.com/Rongmario/Prompt/commit/1b170b9f607b37af36d3f2f93f66f82b4585e27e)]*
- **fluids**: Drive the mechanical pump as a cogwheel and draw its cog *[commit by [@Rongmario](https://github.com/Rongmario) in [5856245](https://github.com/Rongmario/Prompt/commit/5856245a92d371f092960a940d993b9461ecec36)]*
- **kinetics**: Drive the crafter, the arm and the display board as cogwheels *[commit by [@Rongmario](https://github.com/Rongmario) in [1e510cf](https://github.com/Rongmario/Prompt/commit/1e510cf73af2d0b8a6557bd3ad09c548f46be946)]*
- **kinetics**: A steam engine turns the shaft two blocks out into a powered one *[commit by [@Rongmario](https://github.com/Rongmario) in [861f453](https://github.com/Rongmario/Prompt/commit/861f453b2a3aacb336e6a3d33c624d7c89fc2ed7)]*
- **kinetics**: Give the creative motor a finite capacity and fill in the stress values *[commit by [@Rongmario](https://github.com/Rongmario) in [bead9cf](https://github.com/Rongmario/Prompt/commit/bead9cf8827ee71f84d04bb9e72a603cf959156e)]*
- **kinetics**: A broken or turned component stops what it drove diagonally or from afar *[commit by [@Rongmario](https://github.com/Rongmario) in [ecc8d3f](https://github.com/Rongmario/Prompt/commit/ecc8d3f3b92a940b5408d698467689f6467ba9ab)]*
- **logistics**: Pack on power that arrives through the target, and lift arms without a copy *[commit by [@Rongmario](https://github.com/Rongmario) in [8b12cfa](https://github.com/Rongmario/Prompt/commit/8b12cfaea33ecce6ce38df1e17b74061e172f45e)]*
- **logistics**: The weighted ejector throws players *[commit by [@Rongmario](https://github.com/Rongmario) in [28a525a](https://github.com/Rongmario/Prompt/commit/28a525ac68270cf4d0417c21be464bca5c429604)]*
- **logistics**: Send funnel and tunnel flaps to clients as packets *[commit by [@Rongmario](https://github.com/Rongmario) in [96adda7](https://github.com/Rongmario/Prompt/commit/96adda77cd31061103cb7bda8279d7785aa59476)]*
- **logistics**: Brass tunnels serve filtered outputs first and hold intake while synced *[commit by [@Rongmario](https://github.com/Rongmario) in [15d9625](https://github.com/Rongmario/Prompt/commit/15d9625836727a9386063971f50efb8dc834846c)]*
- **logistics**: Funnel amounts, filters, wrench and belt conversion *[commit by [@Rongmario](https://github.com/Rongmario) in [1cea3cf](https://github.com/Rongmario/Prompt/commit/1cea3cf0c362acf2c0d37394cf21aa2dea076e00)]*
- **logistics**: Diagonal chutes hand off to the chute they lean on *[commit by [@Rongmario](https://github.com/Rongmario) in [7272a2b](https://github.com/Rongmario/Prompt/commit/7272a2bc72189487dc851930d9cde33822233e06)]*
- **logistics**: Turn chained conveyor wheels together and keep them upright *[commit by [@Rongmario](https://github.com/Rongmario) in [5fe1f51](https://github.com/Rongmario/Prompt/commit/5fe1f5178c66ac9cecc5a9f65daa9916d3faf5d7)]*
- **logistics**: Order from the stock ticker on a rising edge only *[commit by [@Rongmario](https://github.com/Rongmario) in [4053f9b](https://github.com/Rongmario/Prompt/commit/4053f9b5aed73e9f4f9a044cb5fd656444ad3a33)]*
- **logistics**: Match package addresses with real globs *[commit by [@Rongmario](https://github.com/Rongmario) in [a6d4386](https://github.com/Rongmario/Prompt/commit/a6d438615604fcea40fdde5747076c4ce44c71c9)]*
- **logistics**: Send a package entity's box to clients *[commit by [@Rongmario](https://github.com/Rongmario) in [900794d](https://github.com/Rongmario/Prompt/commit/900794d15aa25c4c028f6809eedafc17bdf33e36)]*
- **logistics**: Packagers stop voiding items, and repackagers doubling them *[commit by [@Rongmario](https://github.com/Rongmario) in [6447014](https://github.com/Rongmario/Prompt/commit/64470143bc701c9e3afadb6567e91be6feb2cb71)]*
- **kinetics**: Turned components and powered gantry shafts reattach *[commit by [@Rongmario](https://github.com/Rongmario) in [8d97539](https://github.com/Rongmario/Prompt/commit/8d975397d7864777d93083fbf3fbaeb515157fbc)]*
- **equipment**: Toolbox releases a swapped slot, and bounds on its packet *[commit by [@Rongmario](https://github.com/Rongmario) in [1ed40b7](https://github.com/Rongmario/Prompt/commit/1ed40b7f1fbf422f1168c25403e8e31ac3f36792)]*
- **redstone**: Links leave the network when their chunk unloads *[commit by [@Rongmario](https://github.com/Rongmario) in [3797f07](https://github.com/Rongmario/Prompt/commit/3797f07203c28647c5f0f461eaef1ab4241b72f9)]*
- **logistics**: Drains and ports keep their items when a contraption lifts them *[commit by [@Rongmario](https://github.com/Rongmario) in [ef5076b](https://github.com/Rongmario/Prompt/commit/ef5076bf928690ef9b4f0aaab77d1c5f571a5602)]*
- **blocks**: Break, neighbour and state change hooks for every smart block entity *[commit by [@Rongmario](https://github.com/Rongmario) in [bbff68f](https://github.com/Rongmario/Prompt/commit/bbff68f4605e753866a8fc88491b7ef1a6f0415a)]*
- **blocks**: Bare copycats, and packages lost or doubled on a chain *[commit by [@Rongmario](https://github.com/Rongmario) in [d45875c](https://github.com/Rongmario/Prompt/commit/d45875c0177387a03f66ce6272db413ed8c688b6)]*
- **assets**: Name a blockstate's model the way 1.12.2 reads it *[commit by [@Rongmario](https://github.com/Rongmario) in [d400a18](https://github.com/Rongmario/Prompt/commit/d400a18e093f9d556cb6bd2c53f437c1a5c4e528)]*
- **trains**: Make a train actually run, and check it in a world *[commit by [@Rongmario](https://github.com/Rongmario) in [695da4b](https://github.com/Rongmario/Prompt/commit/695da4b92ad9400c74d7e5f4c13ddc5c9cf968e3)]*
- **blockEntity**: Keep a block entity across a block state change *[commit by [@Rongmario](https://github.com/Rongmario) in [c82e406](https://github.com/Rongmario/Prompt/commit/c82e406299d57c87e9edf9bdf8f429a676a72719)]*

### Refactor

- **redstone**: Leave the lamp's weak power to vanilla, which already blocks it *[commit by [@Rongmario](https://github.com/Rongmario) in [15e1cbc](https://github.com/Rongmario/Prompt/commit/15e1cbccdfc049ea42c29c755af25c33bf4dfe2c)]*

### Documentation

- Remove references to notes that are kept outside the repository *[commit by [@Rongmario](https://github.com/Rongmario) in [69488fa](https://github.com/Rongmario/Prompt/commit/69488fa7a1d511afebe83c5b7c6b1061d8a7f940)]*
- Drop links to notes that are not in the repository *[commit by [@Rongmario](https://github.com/Rongmario) in [45bbfa8](https://github.com/Rongmario/Prompt/commit/45bbfa801c9533e9227aeacd71b4c1c2364a6d28)]*
- Update the README for CrankShaft instancing *[commit by [@Rongmario](https://github.com/Rongmario) in [a76dd30](https://github.com/Rongmario/Prompt/commit/a76dd30ddf3f26e7e3bf643cffbca5da49f5f9e9)]*
- Add the mod icon and rewrite the README *[commit by [@Rongmario](https://github.com/Rongmario) in [bf19817](https://github.com/Rongmario/Prompt/commit/bf198173c27f8a831e01f3f138762a2e2272e8c8)]*
- Correct statements the code has outgrown *[commit by [@Rongmario](https://github.com/Rongmario) in [ec64901](https://github.com/Rongmario/Prompt/commit/ec649017dcc0a7be4fc8168efe55fdbd98bb156f)]*
- **trains**: Say when a carriage entity goes away *[commit by [@Rongmario](https://github.com/Rongmario) in [9ef67f7](https://github.com/Rongmario/Prompt/commit/9ef67f7af5a7d9528e83d859248bc8aabc6ba4be)]*
- Settle assets on AssetMover and the create namespace *[commit by [@Rongmario](https://github.com/Rongmario) in [e412e22](https://github.com/Rongmario/Prompt/commit/e412e22e02419c07a7ca2fe85389d82ccbcc7254)]*
- Study upstream projects and plan the Create port *[commit by [@Rongmario](https://github.com/Rongmario) in [9eba2fe](https://github.com/Rongmario/Prompt/commit/9eba2fe0cd90f747c455ee52b8d1f41d324fa070)]*

### Testing

- **kinetics**: Check the relay renderers and gauges in the world *[commit by [@Rongmario](https://github.com/Rongmario) in [3737299](https://github.com/Rongmario/Prompt/commit/37372993e230967bda27e8511269aee83689eb64)]*
- **recipes**: Wash through a repeater, which has no block item *[commit by [@Rongmario](https://github.com/Rongmario) in [af2f254](https://github.com/Rongmario/Prompt/commit/af2f254232e23bf265d22ded4b0d2dadb7b07cb1)]*
- **recipes**: Check recipe files, foreign brass and ore names in world *[commit by [@Rongmario](https://github.com/Rongmario) in [ccdbcc6](https://github.com/Rongmario/Prompt/commit/ccdbcc6f2415bb840290881fc863b5ae96207929)]*
- **contraptions**: Check that a structure holds things up the tick it appears *[commit by [@Rongmario](https://github.com/Rongmario) in [a863d50](https://github.com/Rongmario/Prompt/commit/a863d505803fe0e603600f8bf2ab09b85016eddb)]*
- **contraptions**: Check what moves, what it pushes and what its actors do *[commit by [@Rongmario](https://github.com/Rongmario) in [e6319fb](https://github.com/Rongmario/Prompt/commit/e6319fb1cc30a09a6adef9c9810c453220962d9d)]*
- **selfcheck**: Stop the server waiting on the client *[commit by [@Rongmario](https://github.com/Rongmario) in [6a3b8e5](https://github.com/Rongmario/Prompt/commit/6a3b8e57ba8555dd7ab0da0d53ae2b1a42a7b26f)]*
- Check packets, death messages, train status and schedule clicks in world *[commit by [@Rongmario](https://github.com/Rongmario) in [2233763](https://github.com/Rongmario/Prompt/commit/223376340427ba24c27148a89386a0eaeb22a264)]*
- **gui**: Check what a selection lists around its choice *[commit by [@Rongmario](https://github.com/Rongmario) in [e9480c9](https://github.com/Rongmario/Prompt/commit/e9480c97750a85e658dcbd95328f2a65a4cee300)]*
- **selfcheck**: Check the loose ends of parity wave 1 in world *[commit by [@Rongmario](https://github.com/Rongmario) in [56ccda1](https://github.com/Rongmario/Prompt/commit/56ccda119038ebe62a816970e25dd7d99849de35)]*
- **trains**: Check trains in the world *[commit by [@Rongmario](https://github.com/Rongmario) in [8c8394d](https://github.com/Rongmario/Prompt/commit/8c8394db4eacc28da6ab9d2878afcd750b07c2b9)]*
- **contraptions**: In-world checks for carts, clicks and actors *[commit by [@Rongmario](https://github.com/Rongmario) in [92b0a3c](https://github.com/Rongmario/Prompt/commit/92b0a3c105486b39e74842c58b11a6f94ed656ce)]*
- **decoration**: Break a dressed copycat in creative *[commit by [@Rongmario](https://github.com/Rongmario) in [276f608](https://github.com/Rongmario/Prompt/commit/276f608687367241e5d7a261b8e6474cf514f362)]*
- **decoration**: Check slabs, doors, placards, copycats and deployer cooldowns in world *[commit by [@Rongmario](https://github.com/Rongmario) in [6222b6c](https://github.com/Rongmario/Prompt/commit/6222b6c217cb487cbb64bdb39cf1910aeea869b6)]*
- **selfcheck**: Pin the burner's insertion threshold *[commit by [@Rongmario](https://github.com/Rongmario) in [ba9ea5f](https://github.com/Rongmario/Prompt/commit/ba9ea5fb1bc08c4f508ee308a4b666289227a96e)]*
- **selfcheck**: Check burners, buckets, the basin's wake, valves and stacked tanks *[commit by [@Rongmario](https://github.com/Rongmario) in [d418b57](https://github.com/Rongmario/Prompt/commit/d418b57a30814ffec0129f386069a3cfd1155f68)]*
- **contraptions**: Run every mover out, back and through a reload *[commit by [@Rongmario](https://github.com/Rongmario) in [1780013](https://github.com/Rongmario/Prompt/commit/1780013baac16e1429b4573aee5a2caa61846225)]*
- **redstone**: Report a controller that lost its whole tag *[commit by [@Rongmario](https://github.com/Rongmario) in [c8ae982](https://github.com/Rongmario/Prompt/commit/c8ae982de937d6591bb3e0ffc3c0d0a151107c20)]*
- **redstone**: Check diodes, links, tubes, rails, bells, lamps and the controller in world *[commit by [@Rongmario](https://github.com/Rongmario) in [ea62c68](https://github.com/Rongmario/Prompt/commit/ea62c681314be941f3ebfd31f8afd20991748729)]*
- **contraptions**: Land turned tanks, belts, vaults and bells *[commit by [@Rongmario](https://github.com/Rongmario) in [3e2a431](https://github.com/Rongmario/Prompt/commit/3e2a431b32f4c2afe723245680927f990cd21c91)]*
- **equipment**: In-world checks for worn, held and wall-hung equipment *[commit by [@Rongmario](https://github.com/Rongmario) in [a3d220e](https://github.com/Rongmario/Prompt/commit/a3d220e9dfc2c396c74961649420c7a4c6b113bd)]*
- **logistics**: Check filters, frequencies and link range in world *[commit by [@Rongmario](https://github.com/Rongmario) in [6caee19](https://github.com/Rongmario/Prompt/commit/6caee19284fa5e0d0b8d1d9b30c80ebda57d9b82)]*
- **contraptions**: Check bounds, storage, payloads, belts and stabilized riders *[commit by [@Rongmario](https://github.com/Rongmario) in [9308293](https://github.com/Rongmario/Prompt/commit/9308293d8b890a9ace5300a72888306986fc7a86)]*
- **selfcheck**: Fix the wording of the shading failures *[commit by [@Rongmario](https://github.com/Rongmario) in [6e1c975](https://github.com/Rongmario/Prompt/commit/6e1c975ae346c46a8ef493e1f6fbba24b94d2cd5)]*
- **selfcheck**: Client render base, clock, names and defaults *[commit by [@Rongmario](https://github.com/Rongmario) in [80bde4a](https://github.com/Rongmario/Prompt/commit/80bde4a91231cc8f3018eb8dc211a89311066dbf)]*
- **selfcheck**: A sneaking player places a gearbox upright against a wall *[commit by [@Rongmario](https://github.com/Rongmario) in [26cd771](https://github.com/Rongmario/Prompt/commit/26cd7710449ac388a560da4ca6fec2c7aa9cb333)]*
- **selfcheck**: Crafters, fans, crushers, belts, large wheels and gearboxes *[commit by [@Rongmario](https://github.com/Rongmario) in [10f73f5](https://github.com/Rongmario/Prompt/commit/10f73f576ce6f920482c2f766f84f8fef70f9589)]*
- **selfcheck**: Engines, stress values, cog machines, arms and broken drives *[commit by [@Rongmario](https://github.com/Rongmario) in [d846111](https://github.com/Rongmario/Prompt/commit/d846111713616cd8d96a5930d6c2fceb9b44260c)]*
- **selfcheck**: Wrench a funnel of its own *[commit by [@Rongmario](https://github.com/Rongmario) in [a462e1e](https://github.com/Rongmario/Prompt/commit/a462e1e8ca5290ce1983bc43e310b767121a8a99)]*
- **selfcheck**: Chutes, funnels, tunnels and the ejector in a world *[commit by [@Rongmario](https://github.com/Rongmario) in [b5cb711](https://github.com/Rongmario/Prompt/commit/b5cb711493171c62ea7633cb3f22cfc6a0469aae)]*
- **selfcheck**: Stock the ticker check for more than one request *[commit by [@Rongmario](https://github.com/Rongmario) in [f42014c](https://github.com/Rongmario/Prompt/commit/f42014cbfc49d57e2503a2bcf40201c0b386cbfe)]*
- **selfcheck**: Cover packages, addresses, the stock ticker and chain conveyors *[commit by [@Rongmario](https://github.com/Rongmario) in [dad892d](https://github.com/Rongmario/Prompt/commit/dad892defec5402729cdbee6aa5728d5e362e6d3)]*
- **selfcheck**: An emptied toolbox compartment lets go of its slot *[commit by [@Rongmario](https://github.com/Rongmario) in [796e64b](https://github.com/Rongmario/Prompt/commit/796e64bc7d545f690d97c5828299d8610140c552)]*
- **selfcheck**: Block entity lifecycle checks *[commit by [@Rongmario](https://github.com/Rongmario) in [86b46ec](https://github.com/Rongmario/Prompt/commit/86b46ec0e988c5e359201d102c951fc7d59ebe79)]*
- **selfcheck**: A plot per area, and a throwing check is a failing one *[commit by [@Rongmario](https://github.com/Rongmario) in [75a2f16](https://github.com/Rongmario/Prompt/commit/75a2f163233c1addfdb6e228c085b8f13478e01a)]*
- **selfcheck**: Drive the new machines in a world *[commit by [@Rongmario](https://github.com/Rongmario) in [4835e06](https://github.com/Rongmario/Prompt/commit/4835e06cb1eb070f028698c0e60fffd356b76402)]*
- **trains**: Two trains on one line, and a fork in the graph *[commit by [@Rongmario](https://github.com/Rongmario) in [88bf280](https://github.com/Rongmario/Prompt/commit/88bf280210be63b982358b42ebd8422022ac47c6)]*
- Drive a client through a real world and check kinetics end to end *[commit by [@Rongmario](https://github.com/Rongmario) in [1ec3e3b](https://github.com/Rongmario/Prompt/commit/1ec3e3bee297d64fb73ea22ca0bf7caefc2f715a)]*

### Build and Dependencies

- Declare the client and server sides CurseForge requires *[commit by [@Rongmario](https://github.com/Rongmario) in [05b9676](https://github.com/Rongmario/Prompt/commit/05b96760808e34e6f7da10ad48ebbad991c2ec2e)]*
- Set the CurseForge project ID and authors *[commit by [@Rongmario](https://github.com/Rongmario) in [3f463f4](https://github.com/Rongmario/Prompt/commit/3f463f4e106301ca05a26d85b3c440894cddd5ca)]*
- **publishing**: Declare the CurseForge relations *[commit by [@Rongmario](https://github.com/Rongmario) in [ae2cfe5](https://github.com/Rongmario/Prompt/commit/ae2cfe5c28aafd6e22ad3689e69688f3a92adc3a)]*
- **deps**: Update Conventions to 1.9.1 *[commit by [@Rongmario](https://github.com/Rongmario) in [3582f67](https://github.com/Rongmario/Prompt/commit/3582f67d77ad0bde3081f9d5ee66c91abc7f49ca)]*

### CI

- Pass the CurseForge token to the release workflow *[commit by [@Rongmario](https://github.com/Rongmario) in [bd5c97f](https://github.com/Rongmario/Prompt/commit/bd5c97f451360f5f586119cd7ffa5450eb686fe2)]*
- Build from the master branch *[commit by [@Rongmario](https://github.com/Rongmario) in [ab81237](https://github.com/Rongmario/Prompt/commit/ab81237d216f92405a13f12534fdcc59ed06467b)]*

### Other

- Initial commit *[commit by [@Rongmario](https://github.com/Rongmario) in [d0ae277](https://github.com/Rongmario/Prompt/commit/d0ae277e56b7a55c1bdb54f2070e7aad1a76790b)]*


