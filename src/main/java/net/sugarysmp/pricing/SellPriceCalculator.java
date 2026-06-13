package net.sugarysmp.pricing;

import net.minecraft.world.item.Item;
import net.sugarysmp.PriceStore;

public final class SellPriceCalculator {
    private final PriceStore prices;

    public SellPriceCalculator(PriceStore prices) {
        this.prices = prices;
    }

    public SalePrice calculate(Item item, int count) {
        double unitPrice = prices.price(item);
        return new SalePrice(unitPrice, Math.max(0, count), unitPrice * Math.max(0, count));
    }

    public record SalePrice(double unitPrice, int count, double total) {
    }
}
