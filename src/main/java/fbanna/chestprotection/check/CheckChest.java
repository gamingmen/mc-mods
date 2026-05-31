package fbanna.chestprotection.check;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import eu.pb4.sgui.api.gui.SimpleGui;
import fbanna.chestprotection.ChestProtection;
import fbanna.chestprotection.trade.TradeItem;
import fbanna.chestprotection.trade.TradeInventory;
import fbanna.chestprotection.trade.TradeItemList;
import fbanna.chestprotection.trade.profit.ProfitInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class CheckChest {

    public enum status{
        CLEAR,
        ERROR,
        SELL,
        LOCK
    }

    public status chestStatus = status.CLEAR;
    public String author;
    public TradeItemList tradeItems;
    public Container chestInventory;
    public ProfitInventory profitInventory;
    public Level world;
    public BlockPos position;
    private ItemStack stack;

    private SimpleGui screen = null;




    public CheckChest(BlockPos position, Level world) {

        if(world.getBlockEntity(position) instanceof ChestBlockEntity) {

            this.world = world;
            this.position = position;
            this.chestInventory = ChestBlock.getContainer((ChestBlock) world.getBlockState(position).getBlock(), world.getBlockState(position), world, position, true);
            this.stack = this.chestInventory.getItem(0);


            // IF ITS A BOOK
            if(this.stack.getItem() instanceof WrittenBookItem){

                WrittenBookContent book;

                book = this.stack.get(DataComponents.WRITTEN_BOOK_CONTENT);


                // IF ITS A LOCK
                if(Objects.equals(book.title().raw(), "LOCK")) {

                    this.chestStatus = status.LOCK;

                    this.author = book.author();

                // IF ITS A SELL

                } else if (Objects.equals(book.title().raw(), "SELL")) {

                    this.chestStatus = status.ERROR;

                    this.author = book.author();

                    List<Filterable<Component>> pages = book.pages();

                    // CHECK SIZE
                    if(pages.size() == 2){

                        String[] pageList = {pages.get(0).raw().getString(), pages.get(1).raw().getString()};
                        TradeItem[] out = new TradeItem[2];
                        boolean success = true;


                        for (int i = 0; i < 2; i++){
                            TradeItem saveItem;
                            JsonElement element;

                            if(pageList[i].isEmpty()){
                                success = false;
                                break;
                            }

                            try{
                                element = JsonParser.parseString(pageList[i]);
                            } catch (Exception e) {
                                success = false;
                                break;
                            }

                            DataResult<TradeItem> result = TradeItem.CODEC.parse(world.registryAccess().createSerializationContext(JsonOps.INSTANCE), element);

                            if(result.isSuccess()){
                                saveItem = result.getOrThrow();

                                if(!saveItem.getIsItem()) {
                                    for (DataComponentType<?> type : saveItem.getStack().copy().getComponents().keySet()) {

                                        // ADD MORE DEFAULTS
                                        if (type.equals(DataComponents.CONTAINER)) {
                                            saveItem.setItem(Items.SHULKER_BOX);
                                        }
                                    }
                                }

                            } else {
                                ChestProtection.LOGGER.info("Error in parsing, when someone opened a chest! ChestProtection");
                                success = false;
                                break;
                            }

                            out[i] = saveItem;
                        }

                        if(success){
                            this.tradeItems = new TradeItemList(out);
                            this.chestStatus = status.SELL;
                        }
                    }


                    if(this.stack.has(DataComponents.CUSTOM_DATA)){

                        CustomData data = this.stack.get(DataComponents.CUSTOM_DATA);

                        if (data != null){

                            CompoundTag nbt = data.copyTag();

                            if(book.generation() != 0 || (nbt.get("profitInventory") != null && nbt.get("profitInventory").getId() == Tag.TAG_INT_ARRAY)) {
                                this.stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(book.title(), book.author(), 0, book.pages(), book.resolved()));

                                this.profitInventory = new ProfitInventory(this, 54);
                                this.stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, comp -> comp.update(currentNbt -> {
                                    currentNbt.putString("profitInventory", profitInventory.encode());
                                }));

                            } else if(nbt.contains("profitInventory")){

                                String string = nbt.getString("profitInventory").orElse("");
                                JsonElement element;

                                try {
                                    element = JsonParser.parseString(string);

                                    DataResult<ItemContainerContents> result = ItemContainerContents.CODEC.parse(world.registryAccess().createSerializationContext(JsonOps.INSTANCE), element);

                                    if(result.isSuccess()){
                                        this.profitInventory = new ProfitInventory(this, 54, result.getOrThrow().allItemsCopyStream().toList());
                                    } else {
                                        this.profitInventory = new ProfitInventory(this, 54);
                                    }

                                } catch (Exception e) {
                                    this.profitInventory = new ProfitInventory(this, 54);
                                }
                            }
                        }
                    } else {
                        this.profitInventory = new ProfitInventory(this, 54);
                        this.stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, comp -> comp.update(currentNbt -> {
                            currentNbt.putString("profitInventory", profitInventory.encode());
                        }));
                    }
                }
            }
        }
    }

    public boolean isStock(TradeItem product) {
        int total = 0;
        ItemStack stack;

        for(int i = 0; i < this.chestInventory.getContainerSize(); i++){
            stack = this.chestInventory.getItem(i);
            if(TradeInventory.ItemsEqual(stack, product)) {
                total += stack.getCount();
            }
        }

        if (product.getStack().getCount() <= total){
            return true;
        } else {
            return false;
        }
    }

    public void setScreen(SimpleGui screen){
        this.screen = screen;
    }

    public Optional<SimpleGui> getScreen(){
        if(this.screen != null) {
            return Optional.of(this.screen);
        }
        return Optional.empty();
    }

    public Optional<CheckChest> checkSame(BlockPos pos, Level world) {
        if(pos.equals(this.position) && world.equals(this.world)) {
            return Optional.of(this);
        }

        return Optional.empty();
    }

    public void saveTrade(boolean[] isItem, ItemStack[] stacks) {
        List<Filterable<Component>> newPages = new ArrayList<>();
        WrittenBookContent book = this.stack.get(DataComponents.WRITTEN_BOOK_CONTENT);

        int i = 0;

        for (ItemStack transactionStack: stacks) {
            if (transactionStack == null || transactionStack.isEmpty()) {

                if(book != null && book.pages().size()>i){
                    newPages.add(book.pages().get(i));
                } else {
                    newPages.add(Filterable.passThrough(Component.empty()));
                }

            } else {

                TradeItem saveItemCodec = new TradeItem(isItem[i], transactionStack);
                DataResult<JsonElement> result = TradeItem.CODEC.encodeStart(world.registryAccess().createSerializationContext(JsonOps.INSTANCE), saveItemCodec);
                JsonElement jsonElement = result.getOrThrow();
                String json = jsonElement.toString();
                newPages.add(Filterable.passThrough(Component.literal(json)));

            }

            i++;
        }

        WrittenBookContent book1 = new WrittenBookContent(
                book.title(),
                book.author(),
                book.generation(),
                newPages,
                book.resolved()
                );

        this.stack.set(DataComponents.WRITTEN_BOOK_CONTENT, book1);
    }

    public void writeProfitInventory() {
        this.stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, comp -> comp.update(currentNbt -> {
            currentNbt.putString("profitInventory", profitInventory.encode());
        }));
    }
}
