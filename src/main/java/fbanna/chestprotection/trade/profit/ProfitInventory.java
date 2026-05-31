package fbanna.chestprotection.trade.profit;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import fbanna.chestprotection.check.CheckChest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

public class ProfitInventory extends SimpleContainer {

    private final CheckChest trade;
    private boolean writeEnabled = false;

    @Override
    public void setChanged() {
        super.setChanged();
        if (writeEnabled) {
            trade.writeProfitInventory();
        }
    }

    public String encode(){
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < this.getContainerSize(); i++) {
            items.add(this.getItem(i));
        }
        DataResult<JsonElement> result = ItemContainerContents.CODEC.encodeStart(
            trade.world.registryAccess().createSerializationContext(JsonOps.INSTANCE),
            ItemContainerContents.fromItems(items)
        );

        if(result.isSuccess()) {
            return result.getOrThrow().toString();
        }
        return "";
    }

    public ProfitInventory(CheckChest trade, int size, List<ItemStack> stacks) {
        super(size);
        this.trade = trade;

        for(int i = 0; i < stacks.size(); i++){
            this.setItem(i, stacks.get(i));
        }
    }

    public ProfitInventory(CheckChest trade, int size) {
        super(size);
        this.trade = trade;
    }

    public ProfitInventory clone(){
        List<ItemStack> clonedStacks = new ArrayList<>();
        for(int i = 0; i < this.getContainerSize(); i++){
            clonedStacks.add(this.getItem(i).copy());
        }
        return new ProfitInventory(this.trade, this.getContainerSize(), clonedStacks);
    }

    public void open(ServerPlayer player){
        this.writeEnabled = true;
    }

    public void close(){
        this.writeEnabled = false;
    }
}
