import {describe,it,expect} from 'vitest';
import {adjustmentQuantity,calculateDashboard,Product,status} from './models';
const p:Product={id:'1',sku:'SKU',name:'Rice',category:'Grocery',price:120,stockQuantity:5,reorderLevel:5,active:true,version:0,updatedAt:''};
describe('stock rules',()=>{
 it('reports low stock at threshold',()=>expect(status(p)).toBe('Low stock'));
 it('rejects sale beyond available quantity',()=>expect(()=>adjustmentQuantity(p,{operationId:'1',productId:'1',delta:-6,kind:'SALE',reason:'Sale'})).toThrow());
 it('accepts restocking and counts inventory value',()=>{expect(adjustmentQuantity(p,{operationId:'1',productId:'1',delta:3,kind:'RESTOCK',reason:'Delivery'})).toBe(8);expect(calculateDashboard([p],[]).inventoryValue).toBe(600)});
});
