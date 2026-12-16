package io.lakio.krios.storage.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.inventory.VanillaContainers;
import io.lakio.krios.storage.platform.StorageServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * The inventories of the world as each loader's item API shows them to a
 * piece: the rules every transport rests on, on vanilla blocks.
 */
public class InventoryGameTests {

    private static final String BATCH = "krios_storage_inventory";
    private static final BlockPos BLOCK = new BlockPos(3, 1, 3);

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("a_chest_lists_takes_and_gives", InventoryGameTests::aChestListsTakesAndGives),
                test("a_furnace_shows_each_side_its_own_slot", InventoryGameTests::aFurnaceShowsEachSideItsOwnSlot),
                test("a_double_chest_is_one_inventory_from_either_half",
                        InventoryGameTests::aDoubleChestIsOneInventoryFromEitherHalf),
                test("the_container_of_a_block_is_the_one_a_hopper_finds",
                        InventoryGameTests::theContainerOfABlockIsTheOneAHopperFinds),
                test("a_face_that_shows_no_slot_is_closed", InventoryGameTests::aFaceThatShowsNoSlotIsClosed));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 20, 0L, true, body);
    }

    static ItemInventory inventory(GameTestHelper helper, BlockPos pos, Direction side) {
        ItemInventory inventory = StorageServices.INVENTORIES.find(helper.getLevel(), helper.absolutePos(pos), side);
        helper.assertTrue(inventory != null, "the block at " + pos + " shows no inventory from " + side.getName());
        return inventory;
    }

    static int count(ItemInventory inventory, Item item) {
        int total = 0;
        for (ItemStack stack : inventory.contents()) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** A chest takes what fits, lists it, and gives it back; a simulated move changes nothing. */
    private static void aChestListsTakesAndGives(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.CHEST);
        ItemInventory chest = inventory(helper, BLOCK, Direction.UP);
        ItemStack cobble = new ItemStack(Items.COBBLESTONE);
        helper.assertTrue(chest.slots() == 27, "a chest shows " + chest.slots() + " slots, not 27");
        helper.assertTrue(chest.insert(cobble, 70, true) == 70, "a simulated insert of 70 was not accepted whole");
        helper.assertTrue(chest.contents().isEmpty(), "a simulated insert filled the chest");
        helper.assertTrue(chest.insert(cobble, 70, false) == 70, "70 cobblestone did not go in");
        helper.assertTrue(count(chest, Items.COBBLESTONE) == 70, "the chest lists " + count(chest, Items.COBBLESTONE) + ", not 70");
        helper.assertTrue(chest.extract(cobble, 10, true) == 10, "a simulated extract of 10 gave another count");
        helper.assertTrue(count(chest, Items.COBBLESTONE) == 70, "a simulated extract emptied the chest");
        helper.assertTrue(chest.extract(cobble, 10, false) == 10, "10 cobblestone did not come out");
        helper.assertTrue(count(chest, Items.COBBLESTONE) == 60, "the chest lists " + count(chest, Items.COBBLESTONE) + ", not 60");
        helper.assertTrue(chest.extract(new ItemStack(Items.DIAMOND), 5, false) == 0, "diamonds came out of a chest that has none");
        helper.assertTrue(chest.extract(cobble, 500, false) == 60, "asking for more than it holds did not give the rest");
        helper.succeed();
    }

    /**
     * What a hopper reaches is what a piece reaches: a furnace takes its
     * input from above, its fuel from a side, and no input from below.
     */
    private static void aFurnaceShowsEachSideItsOwnSlot(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.FURNACE);
        ItemStack ore = new ItemStack(Items.RAW_IRON);
        ItemStack coal = new ItemStack(Items.COAL);
        helper.assertTrue(inventory(helper, BLOCK, Direction.NORTH).insert(ore, 8, false) == 0, "raw iron went in as fuel");
        helper.assertTrue(inventory(helper, BLOCK, Direction.NORTH).insert(coal, 8, false) == 8, "coal did not go in from a side");
        helper.assertTrue(inventory(helper, BLOCK, Direction.UP).insert(ore, 8, false) == 8, "raw iron did not go in from above");
        helper.assertTrue(inventory(helper, BLOCK, Direction.DOWN).insert(ore, 8, false) == 0, "an item went in from below");
        helper.succeed();
    }

    /**
     * The rule for a machine's face closed to items, on a vanilla container
     * that has such sides. A composter itself is no closed face: with
     * nothing to give yet, it is an inventory all the same.
     */
    private static void aFaceThatShowsNoSlotIsClosed(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COMPOSTER);
        Container composter = VanillaContainers.at(helper.getLevel(), helper.absolutePos(BLOCK));
        helper.assertTrue(!VanillaContainers.closed(composter, Direction.UP), "a composter is closed from above");
        helper.assertTrue(VanillaContainers.closed(composter, Direction.NORTH), "a composter is open from a side");
        inventory(helper, BLOCK, Direction.DOWN);
        helper.setBlock(BLOCK, Blocks.CHEST);
        helper.assertTrue(!VanillaContainers.closed(VanillaContainers.at(helper.getLevel(), helper.absolutePos(BLOCK)),
                Direction.NORTH), "a chest is closed from a side");
        helper.succeed();
    }

    /** A double chest over {@link #BLOCK} and the block to its east. */
    private static void setDoubleChest(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(BLOCK.east(), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
    }

    /**
     * The lookup NeoForge falls back on for a block of a mod that registers
     * no item handler; no vanilla block goes through it there, so it is
     * tested by itself. A double chest comes whole, a block that holds no
     * block entity (a composter) has its container, a furnace has sides.
     */
    private static void theContainerOfABlockIsTheOneAHopperFinds(GameTestHelper helper) {
        setDoubleChest(helper);
        for (BlockPos half : List.of(BLOCK, BLOCK.east())) {
            Container chest = VanillaContainers.at(helper.getLevel(), helper.absolutePos(half));
            helper.assertTrue(chest != null && chest.getContainerSize() == 54, "a half of a double chest gives " + chest);
        }
        BlockPos other = BLOCK.south(2);
        helper.setBlock(other, Blocks.COMPOSTER);
        helper.assertTrue(VanillaContainers.at(helper.getLevel(), helper.absolutePos(other)) instanceof WorldlyContainer,
                "a composter has no container");
        helper.setBlock(other, Blocks.FURNACE);
        helper.assertTrue(VanillaContainers.at(helper.getLevel(), helper.absolutePos(other)) instanceof WorldlyContainer,
                "a furnace has no container with sides");
        helper.setBlock(other, Blocks.STONE);
        helper.assertTrue(VanillaContainers.at(helper.getLevel(), helper.absolutePos(other)) == null, "stone has a container");
        helper.succeed();
    }

    /** The two halves of a double chest show the same 54 slots. */
    private static void aDoubleChestIsOneInventoryFromEitherHalf(GameTestHelper helper) {
        setDoubleChest(helper);
        ItemInventory left = inventory(helper, BLOCK, Direction.UP);
        ItemInventory right = inventory(helper, BLOCK.east(), Direction.UP);
        helper.assertTrue(left.slots() == 54 && right.slots() == 54,
                "the halves show " + left.slots() + " and " + right.slots() + " slots, not 54 each");
        left.insert(new ItemStack(Items.REDSTONE), 100, false);
        helper.assertTrue(count(right, Items.REDSTONE) == 100, "what went in one half is not listed from the other");
        helper.succeed();
    }
}
