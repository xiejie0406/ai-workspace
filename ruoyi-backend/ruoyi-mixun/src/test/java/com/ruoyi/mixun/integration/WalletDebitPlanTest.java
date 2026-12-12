package com.ruoyi.mixun.integration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WalletDebitPlanTest {
    @Test void consumesFreeThenRechargeThenRevenue(){assertEquals(new WalletDebitPlan(3,5,2),WalletDebitPlan.calculate(3,5,7,10));}
    @Test void rejectsInsufficientFunds(){assertThrows(IllegalStateException.class,()->WalletDebitPlan.calculate(3,5,7,16));}
    @Test void handlesLargeTotalWithoutIntegerOverflow(){assertEquals(new WalletDebitPlan(Integer.MAX_VALUE,0,0),WalletDebitPlan.calculate(Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE));}
    @Test void rejectsNegativeAmountAndCorruptBalance(){assertThrows(IllegalArgumentException.class,()->WalletDebitPlan.calculate(1,2,3,-1));assertThrows(IllegalArgumentException.class,()->WalletDebitPlan.calculate(-1,2,3,1));}
}
