package zone.rong.prompt.selfcheck.gametest;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.fluids.pump.PumpBlock;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttributeType;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlock;
import zone.rong.prompt.content.schematics.FlatteningRemap;
import zone.rong.prompt.content.schematics.Schematic;

/** One of Create's 1.21.1 game test structures, with its data rewritten into what this version reads. */
final class ModernStructure {

    /** Blocks 1.12.2 lacks that a test leans on, each as something doing the same job there. */
    private static final Map<String, String> BLOCKS = Map.of(
        "minecraft:target", "minecraft:hay_block",
        "minecraft:lantern", "minecraft:glowstone",
        "minecraft:rooted_dirt", "minecraft:coarse_dirt",
        "minecraft:waxed_cut_copper", "minecraft:bricks",
        "minecraft:netherite_block", "minecraft:obsidian",
        "minecraft:shulker_box", "minecraft:purple_shulker_box",
        // A smouldering burner heats a boiler and smokes, and a soul flame haunts.
        "minecraft:campfire", "create:blaze_burner blaze=smouldering",
        "minecraft:soul_campfire", "create:lit_blaze_burner flame_type=soul");

    /** Items 1.12.2 names otherwise, or has only a near relative of. */
    private static final Map<String, String> ITEMS = Map.of(
        "glistering_melon_slice", "speckled_melon",
        "raw_iron", "iron_ore",
        "andesite_slab", "stone_slab",
        "netherite_sword", "golden_sword",
        "netherite_leggings", "golden_leggings");

    final Schematic schematic;

    /** What this version has nothing to stand for, which a failing test may owe to. */
    final Set<String> missing = new TreeSet<>();

    private final Map<BlockPos, NBTTagCompound> data = new HashMap<>();

    private final NBTTagList entities;

    static ModernStructure load(File file) throws IOException {
        try (InputStream in = Files.newInputStream(file.toPath())) {
            return new ModernStructure(CompressedStreamTools.readCompressed(in));
        }
    }

    private ModernStructure(NBTTagCompound root) {
        modernizePalette(root);
        replaceLeverBarrels(root);
        this.schematic = Schematic.read(root);
        this.missing.addAll(this.schematic.unknown());
        NBTTagList blocks = root.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound entry = blocks.getCompoundTagAt(i);
            if (entry.hasKey("nbt")) {
                NBTTagList pos = entry.getTagList("pos", Constants.NBT.TAG_INT);
                this.data.put(new BlockPos(pos.getIntAt(0), pos.getIntAt(1), pos.getIntAt(2)),
                    entry.getCompoundTag("nbt"));
            }
        }
        this.entities = root.getTagList("entities", Constants.NBT.TAG_COMPOUND);
    }

    /** Where the port holds in the block itself, or in another property, what Create holds in the state. */
    private static void modernizePalette(NBTTagCompound root) {
        NBTTagList palette = root.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < palette.tagCount(); i++) {
            NBTTagCompound entry = palette.getCompoundTagAt(i);
            NBTTagCompound properties = entry.getCompoundTag("Properties");
            // Nothing but water can hold water here, and the one waterlogged block washes what a fan carries.
            String standIn = properties.getString("waterlogged").equals("true") ? "minecraft:water"
                : BLOCKS.get(entry.getString("Name"));
            if (standIn != null) {
                String[] parts = standIn.split("[ =]");
                entry.setString("Name", parts[0]);
                if (parts.length > 1) {
                    properties = new NBTTagCompound();
                    properties.setString(parts[1], parts[2]);
                    entry.setTag("Properties", properties);
                }
            }
            switch (entry.getString("Name")) {
                case "create:belt" -> {
                    BeltSlope slope = BeltSlope.valueOf(properties.getString("slope").toUpperCase(Locale.ROOT));
                    entry.setString("Name", "create:" + AllBlocks.belt(slope).getRegistryName().getPath());
                }
                case "create:steam_engine" -> {
                    String face = properties.getString("face");
                    if (!face.equals("wall")) {
                        properties.setString("facing", face.equals("floor") ? "up" : "down");
                    }
                }
                case "create:nixie_tube" -> properties.setString("face", properties.getString("double_face"));

                // Create's panels face away from their support, these face it.
                case "create:copycat_panel" -> properties.setString("facing",
                    EnumFacing.byName(properties.getString("facing")).getOpposite().getName());
                default -> {}
            }
        }
    }

    /** Barrels load as chests, which no lever can hang from, so a barrel holding one becomes a vault. */
    private static void replaceLeverBarrels(NBTTagCompound root) {
        NBTTagList palette = root.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        NBTTagList blocks = root.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        Map<BlockPos, NBTTagCompound> at = new HashMap<>();
        for (int i = 0; i < blocks.tagCount(); i++) {
            at.put(position(blocks.getCompoundTagAt(i).getTag("pos")), blocks.getCompoundTagAt(i));
        }
        Set<BlockPos> barrels = new HashSet<>();
        at.forEach((pos, block) -> {
            if (name(palette, block).equals("minecraft:barrel")) {
                barrels.add(pos);
            }
        });
        separateChests(palette, at);
        at.forEach((pos, block) -> {
            if (!name(palette, block).equals("minecraft:lever")) {
                return;
            }
            NBTTagCompound properties = palette.getCompoundTagAt(block.getInteger("state"))
                .getCompoundTag("Properties");
            BlockPos support = switch (properties.getString("face")) {
                case "floor" -> pos.down();
                case "ceiling" -> pos.up();
                default -> pos.offset(EnumFacing.byName(properties.getString("facing")).getOpposite());
            };
            if (barrels.contains(support)) {
                NBTTagCompound vault = new NBTTagCompound();
                vault.setString("Name", "create:item_vault");
                NBTTagCompound axis = new NBTTagCompound();
                // Across any barrel beside it, so two of them do not join into one.
                axis.setString("axis", barrels.contains(support.east()) || barrels.contains(support.west())
                    ? "z" : "x");
                vault.setTag("Properties", axis);
                at.get(support).setInteger("state", palette.tagCount());
                palette.appendTag(vault);
            }
        });
    }

    /** Modern chests can stand side by side. Here one of such a pair has to be trapped to stay single. */
    private static void separateChests(NBTTagList palette, Map<BlockPos, NBTTagCompound> at) {
        Set<BlockPos> trapped = new HashSet<>();
        at.forEach((pos, block) -> {
            if (!name(palette, block).equals("minecraft:chest")) {
                return;
            }
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                NBTTagCompound beside = at.get(pos.offset(side));
                if (beside != null && name(palette, beside).equals("minecraft:chest")
                    && !trapped.contains(pos.offset(side))) {
                    trapped.add(pos);
                    return;
                }
            }
        });
        for (BlockPos pos : trapped) {
            NBTTagCompound chest = palette.getCompoundTagAt(at.get(pos).getInteger("state")).copy();
            chest.setString("Name", "minecraft:trapped_chest");
            at.get(pos).setInteger("state", palette.tagCount());
            palette.appendTag(chest);
        }
    }

    private static String name(NBTTagList palette, NBTTagCompound block) {
        return palette.getCompoundTagAt(block.getInteger("state")).getString("Name");
    }

    /** Sets the structure down with its corner at {@code origin}. */
    void place(WorldServer world, BlockPos origin) {
        List<StructureBlockInfo> blocks = this.schematic.blocks();
        for (StructureBlockInfo info : blocks) {
            world.setBlockState(origin.add(info.pos()), info.state(), 2 | 16);
        }
        // Some blocks settle their own state on being added, before their neighbours were there.
        for (StructureBlockInfo info : blocks) {
            BlockPos pos = origin.add(info.pos());
            if (info.state().getBlock() != Blocks.AIR && world.getBlockState(pos) != info.state()) {
                world.setBlockState(pos, info.state(), 2 | 16);
            }
        }
        for (StructureBlockInfo info : blocks) {
            BlockPos pos = origin.add(info.pos());
            NBTTagCompound modern = this.data.get(info.pos());
            TileEntity blockEntity = world.getTileEntity(pos);
            if (modern == null || blockEntity == null) {
                continue;
            }
            // Create turns a pump saved this way round as it loads.
            if (info.state().getBlock() instanceof PumpBlock && modern.getBoolean("Reversed")) {
                world.setBlockState(pos, info.state().withProperty(PumpBlock.FACING,
                    info.state().getValue(PumpBlock.FACING).getOpposite()), 2 | 16);
                blockEntity = world.getTileEntity(pos);
            }
            NBTTagCompound saved = blockEntity.writeToNBT(new NBTTagCompound());
            NBTTagCompound translated = this.blockEntity(modern, pos);
            translated.getKeySet().forEach(key -> saved.setTag(key, translated.getTag(key)));
            if (info.state().getBlock() instanceof ItemVaultBlock && translated.hasKey("Items")) {
                saved.setTag("Inventory", vaultInventory(translated));
                saved.setInteger("Size", 1);
                saved.setInteger("Length", 1);
            }
            blockEntity.readFromNBT(saved);
        }
        // Comparators read their neighbour only once everything has its contents.
        for (StructureBlockInfo info : blocks) {
            BlockPos pos = origin.add(info.pos());
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity != null) {
                blockEntity.markDirty();
            }
            world.notifyNeighborsOfStateChange(pos, info.state().getBlock(), false);
        }
        this.spawnEntities(world, origin);
    }

    private static NBTTagCompound vaultInventory(NBTTagCompound barrel) {
        NBTTagList items = barrel.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < items.tagCount(); i++) {
            items.getCompoundTagAt(i).setInteger("Slot", i);
        }
        NBTTagCompound inventory = new NBTTagCompound();
        inventory.setInteger("Size", 20);
        inventory.setTag("Items", items);
        return inventory;
    }

    private NBTTagCompound blockEntity(NBTTagCompound modern, BlockPos pos) {
        String id = modern.getString("id").replace("create:", "");
        NBTTagCompound tag = modern.copy();
        for (String key : new String[] { "id", "Speed", "Source", "Network", "NeedsSpeedUpdate", "Owner" }) {
            tag.removeTag(key);
        }
        // Where the structure stood when it was saved, to move the positions it holds by.
        BlockPos saved = tag.hasKey("LastKnownPos") ? position(tag.getTag("LastKnownPos")) : null;
        this.translate(tag);
        if (saved != null) {
            BlockPos shift = pos.subtract(saved);
            tag.setTag("LastKnownPos", NBTUtil.createPosTag(pos));
            if (modern.hasKey("Controller")) {
                tag.setTag("Controller", NBTUtil.createPosTag(position(modern.getTag("Controller")).add(shift)));
            }
        }
        // A rope's length is saved as a value being chased, which the port keeps as the value alone.
        if (tag.getTag("Offset") instanceof NBTTagCompound chased) {
            tag.setFloat("Offset", chased.getFloat("Value"));
        }
        // Positions of the world the structure was saved in, which the port writes as longs.
        for (String key : new ArrayList<>(tag.getKeySet())) {
            if (tag.getTag(key) instanceof NBTTagIntArray && !key.equals("Controller")
                && !key.equals("LastKnownPos")) {
                tag.removeTag(key);
            }
        }
        switch (id) {
            case "belt" -> {
                // Without a length the belt joins itself up again.
                tag.removeTag("Length");
                tag.removeTag("Controller");
            }
            case "fluid_tank", "creative_fluid_tank" -> {
                if (tag.hasKey("TankContent")) {
                    tag.setTag("Tank", tag.getTag("TankContent"));
                }
            }
            case "spout" -> {
                if (tag.hasKey("Tanks")) {
                    tag.setTag("FluidTanks", tag.getTag("Tanks"));
                }
            }
            case "brass_tunnel" -> {
                NBTTagList filters = tag.getTagList("Filters", Constants.NBT.TAG_COMPOUND);
                for (int i = 0; i < filters.tagCount(); i++) {
                    NBTTagCompound filter = filters.getCompoundTagAt(i);
                    tag.setTag("Filter_" + EnumFacing.byIndex(filter.getInteger("Side")).getName(), filter);
                }
            }
            case "mechanical_arm" -> {
                NBTTagList inputs = new NBTTagList();
                NBTTagList outputs = new NBTTagList();
                NBTTagList points = modern.getTagList("InteractionPoints", Constants.NBT.TAG_COMPOUND);
                for (int i = 0; i < points.tagCount(); i++) {
                    NBTTagCompound point = points.getCompoundTagAt(i);
                    NBTTagCompound out = new NBTTagCompound();
                    out.setLong("Offset", position(point.getTag("Pos")).toLong());
                    (point.getString("Mode").equals("TAKE") ? inputs : outputs).appendTag(out);
                }
                tag.setTag("Inputs", inputs);
                tag.setTag("Outputs", outputs);
            }
            case "mechanical_crafter" -> {
                NBTTagCompound input = tag.getCompoundTag("ConnectedInput");
                NBTTagList offsets = input.getTagList("Data", Constants.NBT.TAG_COMPOUND);
                NBTTagList out = new NBTTagList();
                for (int i = 0; i < offsets.tagCount(); i++) {
                    NBTTagCompound offset = new NBTTagCompound();
                    offset.setLong("Offset", position(offsets.getCompoundTagAt(i)).toLong());
                    out.appendTag(offset);
                }
                input.setTag("Data", out);
            }
            case "display_link" -> {
                tag.setLong("TargetOffset", position(modern.getTag("TargetOffset")).toLong());
                String source = modern.getCompoundTag("Source").getString("Id");
                tag.setString("Source", source.substring(source.indexOf("_source_") + "_source_".length()));
                tag.removeTag("SourceConfig");
            }
            case "deployer" -> {
                tag.setInteger("Mode", DeployerBlockEntity.Mode.valueOf(modern.getString("Mode")).ordinal());
                tag.setInteger("State", 0);
                tag.setInteger("Timer", 0);
            }
            case "blaze_heater" -> {
                tag.setInteger("FuelLevel", modern.getInteger("fuelLevel"));
                tag.setInteger("BurnTimeRemaining", modern.getInteger("burnTimeRemaining"));
                tag.setBoolean("IsCreative", modern.getBoolean("isCreative"));
            }
            case "nixie_tube" -> {
                tag.removeTag("CustomText");
                tag.removeTag("RawCustomText");
            }
            case "flap_display" -> {
                tag.removeTag("Display0");
                tag.removeTag("Display1");
            }
            case "fluid_pipe", "glass_fluid_pipe", "smart_fluid_pipe", "mechanical_pump", "fluid_valve" -> {
                for (EnumFacing side : EnumFacing.values()) {
                    tag.removeTag(side.getName());
                }
            }
            default -> {}
        }
        return tag;
    }

    /** Rewrites every item, fluid and block state nested anywhere in the data. */
    private void translate(NBTTagCompound tag) {
        for (String key : new ArrayList<>(tag.getKeySet())) {
            NBTBase value = tag.getTag(key);
            if (value instanceof NBTTagCompound compound) {
                if (key.equals("TankContent")) {
                    tag.setTag(key, compound.hasKey("Fluid")
                        ? this.fluid(compound.getCompoundTag("Fluid")) : new NBTTagCompound());
                } else if (key.equals("Material") && compound.hasKey("Name")) {
                    IBlockState state = FlatteningRemap.resolve(compound.getString("Name"),
                        compound.getCompoundTag("Properties"));
                    tag.setTag(key, NBTUtil.writeBlockState(new NBTTagCompound(),
                        state == null ? Blocks.AIR.getDefaultState() : state));
                } else {
                    tag.setTag(key, this.value(compound));
                }
            } else if (value instanceof NBTTagList list && list.getTagType() == Constants.NBT.TAG_COMPOUND) {
                NBTTagList out = new NBTTagList();
                for (int i = 0; i < list.tagCount(); i++) {
                    out.appendTag(this.value(list.getCompoundTagAt(i)));
                }
                tag.setTag(key, out);
            }
        }
    }

    private NBTTagCompound value(NBTTagCompound compound) {
        if (compound.hasKey("id", Constants.NBT.TAG_STRING)
            && (compound.hasKey("count") || compound.hasKey("Count"))) {
            NBTTagCompound out = this.stack(compound).writeToNBT(new NBTTagCompound());
            if (compound.hasKey("Slot")) {
                out.setInteger("Slot", compound.getInteger("Slot"));
            }
            return out;
        }
        this.translate(compound);
        return compound;
    }

    private ItemStack stack(NBTTagCompound modern) {
        String name = modern.getString("id");
        Item item = item(name);
        if (item == null) {
            this.missing.add(name);
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, 1, meta(name));
        stack.setCount(modern.hasKey("count") ? modern.getInteger("count") : modern.getInteger("Count"));

        NBTTagCompound old = modern.getCompoundTag("tag");
        if (old.hasKey("Items")) {
            NBTTagCompound filter = new NBTTagCompound();
            NBTTagCompound items = old.getCompoundTag("Items").copy();
            this.translate(items);
            filter.setTag("Items", items.getTagList("Items", Constants.NBT.TAG_COMPOUND));
            filter.setBoolean("Blacklist", old.getBoolean("Blacklist"));
            filter.setBoolean("RespectNbt", old.getBoolean("RespectNBT"));
            stack.setTagCompound(filter);
        }

        NBTTagCompound components = modern.getCompoundTag("components");
        if (components.hasKey("minecraft:damage")) {
            stack.setItemDamage(components.getInteger("minecraft:damage"));
        }
        if (components.hasKey("minecraft:unbreakable")) {
            stack.setTagInfo("Unbreakable", new net.minecraft.nbt.NBTTagByte((byte) 1));
        }
        for (String key : new String[] { "minecraft:enchantments", "minecraft:stored_enchantments" }) {
            NBTTagCompound levels = components.getCompoundTag(key).getCompoundTag("levels");
            for (String id : levels.getKeySet()) {
                Enchantment enchantment = Enchantment.getEnchantmentByLocation(id);
                if (enchantment == null) {
                    this.missing.add(id);
                } else if (stack.getItem() == Items.ENCHANTED_BOOK) {
                    ItemEnchantedBook.addEnchantment(stack,
                        new EnchantmentData(enchantment, levels.getInteger(id)));
                } else {
                    stack.addEnchantment(enchantment, levels.getInteger(id));
                }
            }
        }
        if (components.hasKey("minecraft:potion_contents")) {
            PotionType potion = PotionType.getPotionTypeForName(
                components.getCompoundTag("minecraft:potion_contents").getString("potion"));
            PotionUtils.addPotionToItemStack(stack, potion);
        }
        NBTTagList attributes = components.getTagList("create:attribute_filter_matched_attributes",
            Constants.NBT.TAG_COMPOUND);
        if (!attributes.isEmpty()) {
            List<ItemAttribute.Entry> entries = new ArrayList<>();
            for (int i = 0; i < attributes.tagCount(); i++) {
                NBTTagCompound entry = attributes.getCompoundTagAt(i);
                NBTTagCompound attribute = entry.getCompoundTag("attribute");
                String type = attribute.getString("type").replace("create:", "");
                String value = attribute.getString("value");
                if (value.equals("c:storage_blocks")) {
                    value = "blockBrass";
                }
                ItemAttribute read = null;
                for (ItemAttributeType known : ItemAttributeType.values()) {
                    if (known.id().equals(type)) {
                        read = new ItemAttribute(known, value);
                    }
                }
                if (read == null) {
                    this.missing.add("attribute " + type);
                } else {
                    entries.add(new ItemAttribute.Entry(read, entry.getBoolean("inverted")));
                }
            }
            FilterItem.setAttributes(stack, FilterItem.getAttributeMode(stack), entries);
        }
        return stack;
    }

    private static @Nullable Item item(String name) {
        ResourceLocation id = new ResourceLocation(name);
        String path = ITEMS.getOrDefault(id.getPath(), id.getPath());
        if (id.getNamespace().equals("minecraft")) {
            Item item = Item.getByNameOrId("minecraft:" + path);
            if (item != null) {
                return item;
            }
            IBlockState state = FlatteningRemap.resolve("minecraft:" + path, new NBTTagCompound());
            if (state != null) {
                Item block = Item.getItemFromBlock(state.getBlock());
                return block == Items.AIR ? null : block;
            }
        }
        return Item.REGISTRY.getObject(new ResourceLocation(Prompt.ID, path));
    }

    /** The damage value picking the variant, for names that became one item with several. */
    private static int meta(String name) {
        IBlockState state = name.startsWith("minecraft:") && Item.getByNameOrId(name) == null
            ? FlatteningRemap.resolve(name, new NBTTagCompound()) : null;
        if (state == null) {
            return 0;
        }
        Block block = state.getBlock();
        return block.damageDropped(state);
    }

    NBTTagCompound fluid(NBTTagCompound modern) {
        String id = modern.getString("id");
        if (id.isEmpty()) {
            return new NBTTagCompound();
        }
        Fluid fluid = id.equals("create:potion") ? AllFluids.POTION
            : FluidRegistry.getFluid(new ResourceLocation(id).getPath());
        if (fluid == null) {
            this.missing.add("fluid " + id);
            return new NBTTagCompound();
        }
        FluidStack stack = new FluidStack(fluid, modern.getInteger("amount"));
        NBTTagCompound potion = modern.getCompoundTag("components").getCompoundTag("minecraft:potion_contents");
        if (potion.hasKey("potion")) {
            stack.tag = new NBTTagCompound();
            stack.tag.setString("Potion", potion.getString("potion"));
            stack.tag.setString("Bottle", "REGULAR");
        }
        return stack.writeToNBT(new NBTTagCompound());
    }

    private static BlockPos position(NBTBase tag) {
        if (tag instanceof NBTTagIntArray array) {
            int[] values = array.getIntArray();
            return new BlockPos(values[0], values[1], values[2]);
        }
        if (tag instanceof NBTTagList list) {
            return new BlockPos(list.getIntAt(0), list.getIntAt(1), list.getIntAt(2));
        }
        NBTTagCompound compound = (NBTTagCompound) tag;
        return new BlockPos(compound.getInteger("X"), compound.getInteger("Y"), compound.getInteger("Z"));
    }

    private void spawnEntities(WorldServer world, BlockPos origin) {
        for (int i = 0; i < this.entities.tagCount(); i++) {
            NBTTagCompound entry = this.entities.getCompoundTagAt(i);
            NBTTagCompound modern = entry.getCompoundTag("nbt");
            NBTTagList offset = entry.getTagList("pos", Constants.NBT.TAG_DOUBLE);
            Vec3d pos = new Vec3d(origin.getX() + offset.getDoubleAt(0), origin.getY() + offset.getDoubleAt(1),
                origin.getZ() + offset.getDoubleAt(2));
            String id = modern.getString("id");
            Entity entity;
            if (id.equals(Prompt.ID + ":super_glue")) {
                NBTTagCompound glue = modern.copy();
                NBTTagList at = new NBTTagList();
                at.appendTag(new NBTTagDouble(pos.x));
                at.appendTag(new NBTTagDouble(pos.y));
                at.appendTag(new NBTTagDouble(pos.z));
                glue.setTag("Pos", at);
                glue.removeTag("UUID");
                entity = EntityList.createEntityFromNBT(glue, world);
            } else if (id.equals(Prompt.ID + ":seat") || id.equals(Prompt.ID + ":carriage_contraption")) {
                // The tests put their own riders in seats, and the one saved carriage is in no test.
                continue;
            } else {
                entity = EntityList.createEntityByIDFromName(new ResourceLocation(id), world);
                if (entity != null) {
                    entity.setPosition(pos.x, pos.y, pos.z);
                    this.equip(entity, modern);
                }
            }
            if (entity == null) {
                this.missing.add("entity " + id);
            } else {
                world.spawnEntity(entity);
            }
        }
    }

    private void equip(Entity entity, NBTTagCompound modern) {
        if (entity instanceof EntitySheep sheep) {
            sheep.setFleeceColor(EnumDyeColor.byMetadata(modern.getInteger("Color")));
        } else if (entity instanceof EntityMinecartChest cart) {
            NBTTagList items = modern.getTagList("Items", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < items.tagCount(); i++) {
                NBTTagCompound item = items.getCompoundTagAt(i);
                cart.setInventorySlotContents(item.getInteger("Slot"), this.stack(item));
            }
        } else if (entity instanceof EntityArmorStand stand) {
            NBTTagList armor = modern.getTagList("ArmorItems", Constants.NBT.TAG_COMPOUND);
            EntityEquipmentSlot[] slots = { EntityEquipmentSlot.FEET, EntityEquipmentSlot.LEGS,
                EntityEquipmentSlot.CHEST, EntityEquipmentSlot.HEAD };
            for (int i = 0; i < armor.tagCount() && i < slots.length; i++) {
                if (armor.getCompoundTagAt(i).hasKey("id")) {
                    stand.setItemStackToSlot(slots[i], this.stack(armor.getCompoundTagAt(i)));
                }
            }
        }
    }
}
