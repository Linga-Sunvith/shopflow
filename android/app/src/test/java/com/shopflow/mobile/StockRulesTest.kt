package com.shopflow.mobile
import com.shopflow.mobile.domain.*
import org.junit.Assert.*
import org.junit.Test
class StockRulesTest {
    private val product=Product("1","RICE","Rice","Grocery",120.0,5,3,true,0,"")
    @Test fun saleRemovesStock(){assertEquals(-3,StockRules.delta(Kind.SALE,3))}
    @Test fun restockAddsStock(){assertEquals(10,StockRules.delta(Kind.RESTOCK,10))}
    @Test fun correctionCanRemoveStock(){assertEquals(-2,StockRules.delta(Kind.CORRECTION,-2))}
    @Test(expected=IllegalArgumentException::class) fun rejectsNegativeInventory(){StockRules.validate(product,-6,"Sale")}
    @Test(expected=IllegalArgumentException::class) fun rejectsEmptyReason(){StockRules.validate(product,1," ")}
}
