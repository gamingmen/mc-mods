package fbanna.chestprotection.trade;

import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import fbanna.chestprotection.ChestProtection;
import fbanna.chestprotection.check.CheckChest;
import fbanna.chestprotection.trade.profit.ProfitScreen;
import fbanna.chestprotection.trade.setup.SetupScreen;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Objects;

public class TradeScreen extends SimpleGui {

    private final CheckChest trade;
    private TradeInventory tradeInventory;

    private final GuiElementBuilder accept;

    public TradeScreen(ServerPlayer player, CheckChest trade) {
        super(MenuType.GENERIC_9x3, player, false);

        trade.setScreen(this);

        this.trade = trade;

        this.accept = new GuiElementBuilder()
                .setItem(Items.RED_BANNER)
                .setName(Component.literal("NO MONEY"))
                .setCallback(((index, clickType, action, gui) -> {
                    this.tradeInventory.doTrade();
                }));

        this.tradeInventory = new TradeInventory(this, trade, player, 21);

        getBanner();

        for( int i = 0; i<3; i++ ){
            setSlot((i*9)+7, new ItemStack(Items.BLACK_STAINED_GLASS_PANE, 1));
        }

        GuiElementBuilder[] tradeItems = new GuiElementBuilder[2];

        for (int i = 0; i < tradeItems.length; i++) {
            tradeItems[i] = new GuiElementBuilder().setItem(this.trade.tradeItems.get(i).getStack().getItem());

            DataComponentMap components = this.trade.tradeItems.get(i).getStack().copy().getComponents();

            for(DataComponentType<?> component: components.keySet()) {
                tradeItems[i].setComponent((DataComponentType) component, this.trade.tradeItems.get(i).getStack().getComponents().get(component));
            }

            tradeItems[i].setLore(List.of(Component.literal(String.valueOf(this.trade.tradeItems.get(i).getStack().getCount()))));
        }

        if(Objects.equals(this.trade.author, player.getName().getString())){
            this.setTitle(Component.literal("Your shop"));

            GuiElementBuilder setup = new GuiElementBuilder()
                    .setItem(Items.PAPER)
                    .setName(Component.literal("Setup"))
                    .setCallback((index, clickType, action, gui) -> {
                        this.close();
                        SimpleGui setupGui = new SetupScreen(this.getPlayer(), this.trade);
                        ChestProtection.SHOPS.add(this.trade);
                        setupGui.open();
                    });

            setSlot(25, setup);

            tradeItems[0].setCallback((index, clickType, action, gui) -> {
                this.close();
                SimpleGui profitGui = new ProfitScreen(this.getPlayer(), this.trade);
                ChestProtection.SHOPS.add(this.trade);
                profitGui.open();
            }).glow();

            tradeItems[1].setCallback((index, clickType, action, gui) -> {
                this.close();
                player.openMenu((this.trade.world.getBlockState(this.trade.position)).getMenuProvider(this.trade.world, this.trade.position));
            }).glow();
        } else {
            this.setTitle(Component.literal(trade.author + "'s shop"));
        }

        setSlot(8, tradeItems[0]);
        setSlot(26, tradeItems[1]);

        int slotNumber = 0;

        while(getFirstEmptySlot() != -1){
            setSlot(getFirstEmptySlot(), new Slot(tradeInventory, slotNumber, 0,0));
            slotNumber++;
        }
    }

    public void getBanner() {
        if (!this.trade.isStock(this.trade.tradeItems.getProduct())) {
            this.accept.setItem(Items.BARRIER)
                    .setName(Component.literal("No stock! contact " + this.trade.author));

        } else if (!this.tradeInventory.canFit()) {
            this.accept.setItem(Items.BARRIER)
                    .setName(Component.literal("Profit full! contact " + this.trade.author));

        } else if (!this.tradeInventory.checkTrade()){
            this.accept.setItem(Items.RED_BANNER)
                    .setName(Component.literal("NO MONEY"));

        } else {
            this.accept.setItem(Items.LIME_BANNER)
                    .setName(Component.literal("PURCHASE"));
        }
        this.setSlot(17, this.accept);
    }

    @Override
    public void afterRemoval(){
        this.tradeInventory.dropAll();
        ChestProtection.SHOPS.remove(this.trade);
    }
}
