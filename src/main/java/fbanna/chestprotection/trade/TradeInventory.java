package fbanna.chestprotection.trade;

import fbanna.chestprotection.ChestProtection;
import fbanna.chestprotection.check.CheckChest;
import fbanna.chestprotection.trade.profit.ProfitInventory;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class TradeInventory extends SimpleContainer {

    private final TradeScreen screen;
    private final CheckChest trade;
    private final ServerPlayer player;

    public TradeInventory(TradeScreen screen, CheckChest trade, ServerPlayer player, int size) {
        super(size);
        this.screen = screen;
        this.trade = trade;
        this.player = player;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        screen.getBanner();
    }

    public void dropAll() {
        for(int i = 0; i < this.getContainerSize(); i++){
            ItemStack stack = this.getItem(i);
            if (!stack.isEmpty()){
                boolean wasAdded = this.player.getInventory().add(stack);
                if (!wasAdded) {
                    this.player.drop(stack, false);
                }
            }
        }
    }

    private static boolean ItemComponentEquals(ItemStack original, TypedDataComponent<?> component) {
        for (TypedDataComponent<?> type: original.getComponents()) {
            if(type.equals(component)) {
                return true;
            }
        }
        return false;
    }

    public static boolean ItemsEqual(ItemStack stack1ORIGINAL, TradeItem tradeItemORIGINAL){
        ItemStack stack = stack1ORIGINAL.copy();
        TradeItem tradeStack = tradeItemORIGINAL.copy();

        if(stack1ORIGINAL.isEmpty()){
            return false;
        }

        if(tradeStack.getIsItem() && stack.getItem() != tradeStack.getStack().getItem()){
            return false;
        }

        for (TypedDataComponent<?> type: tradeStack.getStack().getComponents()) {
            if(!ItemComponentEquals(stack, type)){
                return false;
            }
        }

        return true;
    }

    public boolean canFit() {
        List<ItemStack> stacks = getCostStacks();

        if(stacks.isEmpty()) {
            stacks.add(this.trade.tradeItems.getProductStack());
        }

        ProfitInventory profitInventory = this.trade.profitInventory.clone();

        for(ItemStack costStack: stacks){
            ItemStack remaining = profitInventory.addItem(costStack);
            if(!remaining.isEmpty()){
                return false;
            }
        }
        return true;
    }

    public List<ItemStack> getCostStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for(int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItem(i);
            if(ItemsEqual(stack, this.trade.tradeItems.getCost())){
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public boolean checkTrade(){
        int total = 0;
        for(ItemStack stack: getCostStacks()){
            total += stack.getCount();
        }
        return total >= this.trade.tradeItems.getCostStack().getCount();
    }

    public void doTrade() {
        ArrayList<Integer> costSlots = new ArrayList<>();
        List<ItemStack> costStacks = new ArrayList<>();
        int costTotal = 0;
        int costCountdown;

        ArrayList<Integer> productSlots = new ArrayList<>();
        List<ItemStack> productStacks = new ArrayList<>();
        int productTotal = 0;
        int productCountdown;

        for(int i = 0; i < this.getContainerSize(); i++){
            if (ItemsEqual(this.getItem(i), this.trade.tradeItems.getCost())){
                costTotal += this.getItem(i).getCount();
                costSlots.add(i);
            }
        }

        for(int i = 0; i < this.trade.chestInventory.getContainerSize(); i++){
            if (ItemsEqual(this.trade.chestInventory.getItem(i), this.trade.tradeItems.getProduct())){
                productTotal += this.trade.chestInventory.getItem(i).getCount();
                productSlots.add(i);
            }
        }

        if(
                costTotal >= this.trade.tradeItems.getCostStack().getCount() &&
                productTotal >= this.trade.tradeItems.getProductStack().getCount() &&
                this.canFit()
        ){
            costCountdown = this.trade.tradeItems.getCostStack().getCount();
            productCountdown = this.trade.tradeItems.getProductStack().getCount();

            ItemStack stack;

            for(int slot: costSlots){
                if (costCountdown > 0){
                    stack = this.getItem(slot);
                    if(costCountdown >= stack.getCount()){
                        costStacks.add(stack);
                        this.setItem(slot, Items.AIR.getDefaultInstance());
                        costCountdown -= stack.getCount();
                    } else {
                        costStacks.add(stack.copyWithCount(costCountdown));
                        this.setItem(slot, stack.copyWithCount(stack.getCount() - costCountdown));
                        costCountdown = 0;
                    }
                } else {
                    break;
                }
            }

            for(int slot: productSlots){
                if (productCountdown > 0){
                    stack = this.trade.chestInventory.getItem(slot);
                    if(productCountdown >= stack.getCount()){
                        productStacks.add(stack);
                        this.trade.chestInventory.setItem(slot, Items.AIR.getDefaultInstance());
                        productCountdown -= stack.getCount();
                    } else {
                        productStacks.add(stack.copyWithCount(productCountdown));
                        this.trade.chestInventory.setItem(slot, stack.copyWithCount(stack.getCount() - productCountdown));
                        productCountdown = 0;
                    }
                } else {
                    break;
                }
            }

            for(ItemStack productStack: productStacks){
                player.drop(this.addItem(productStack), false);
            }

            for(ItemStack costStack: costStacks){
                ItemStack remaining = this.trade.profitInventory.addItem(costStack);
                if(!remaining.isEmpty()){
                    ChestProtection.LOGGER.info("COULDNT FIT IT IN ????");
                }
            }

            this.trade.writeProfitInventory();
        }

        screen.getBanner();
    }
}
