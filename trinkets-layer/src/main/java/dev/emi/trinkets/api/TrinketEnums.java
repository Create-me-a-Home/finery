package dev.emi.trinkets.api;

import io.wispforest.accessories.api.DropRule;

public class TrinketEnums {

    public enum DropRule {
        KEEP, DROP, DESTROY, DEFAULT;

        static public boolean has(String name) {
            dev.emi.trinkets.api.TrinketEnums.DropRule[] rules = dev.emi.trinkets.api.TrinketEnums.DropRule.values();

            for (dev.emi.trinkets.api.TrinketEnums.DropRule rule : rules) {
                if (rule.toString().equals(name)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static io.wispforest.accessories.api.DropRule convert(dev.emi.trinkets.api.TrinketEnums.DropRule dropRule){
        return switch (dropRule){
            case KEEP -> io.wispforest.accessories.api.DropRule.KEEP;
            case DROP -> io.wispforest.accessories.api.DropRule.DROP;
            case DESTROY -> io.wispforest.accessories.api.DropRule.DESTROY;
            case DEFAULT -> io.wispforest.accessories.api.DropRule.DEFAULT;
        };
    }

    public static dev.emi.trinkets.api.TrinketEnums.DropRule convert(io.wispforest.accessories.api.DropRule dropRule){
        return switch (dropRule){
            case KEEP -> dev.emi.trinkets.api.TrinketEnums.DropRule.KEEP;
            case DROP -> dev.emi.trinkets.api.TrinketEnums.DropRule.DROP;
            case DESTROY -> dev.emi.trinkets.api.TrinketEnums.DropRule.DESTROY;
            case DEFAULT -> dev.emi.trinkets.api.TrinketEnums.DropRule.DEFAULT;
        };
    }
}
