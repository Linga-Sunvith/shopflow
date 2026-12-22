export type Role='ADMIN'|'STAFF';
export interface User {id:string;email:string;displayName:string;role:Role}
export interface Session {token:string;expiresAt:string;user:User;demo?:boolean}
export interface Product {id:string;sku:string;name:string;category:string;price:number;stockQuantity:number;reorderLevel:number;active:boolean;version:number;updatedAt:string}
export type ProductInput=Pick<Product,'sku'|'name'|'category'|'price'|'reorderLevel'|'active'>;
export type Kind='SALE'|'RESTOCK'|'CORRECTION';
export interface Adjustment {operationId:string;productId:string;delta:number;kind:Kind;reason:string}
export interface Movement {operationId:string;productId:string;productName:string;sku:string;actor:string;delta:number;kind:Kind;reason:string;quantityAfter:number;createdAt:string}
export interface AdjustmentResult {movement:Movement;product:Product;replayed:boolean}
export interface Dashboard {activeProducts:number;totalUnits:number;lowStock:number;inventoryValue:number;lowStockProducts:Product[];recentMovements:Movement[]}
export const money=(value:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(value);
export const timestamp=(s:string)=>new Intl.DateTimeFormat('en-IN',{dateStyle:'medium',timeStyle:'short'}).format(new Date(s));
export const status=(p:Product)=>!p.active?'Archived':p.stockQuantity===0?'Out of stock':p.stockQuantity<=p.reorderLevel?'Low stock':'In stock';
export function calculateDashboard(products:Product[],movements:Movement[]):Dashboard {
  const active=products.filter(p=>p.active); const low=active.filter(p=>p.stockQuantity<=p.reorderLevel).sort((a,b)=>a.stockQuantity-b.stockQuantity);
  return {activeProducts:active.length,totalUnits:active.reduce((s,p)=>s+p.stockQuantity,0),lowStock:low.length,inventoryValue:active.reduce((s,p)=>s+p.price*p.stockQuantity,0),lowStockProducts:low.slice(0,6),recentMovements:movements.slice(0,8)};
}
export function adjustmentQuantity(p:Product,a:Adjustment){
  if(!p.active)throw Error('Product is archived');
  if(!Number.isInteger(a.delta)||a.delta===0||Math.abs(a.delta)>1000000||!a.reason.trim()||(a.kind==='SALE'&&a.delta>0)||(a.kind==='RESTOCK'&&a.delta<0))throw Error('Enter a valid adjustment and reason');
  const next=p.stockQuantity+a.delta;
  if(next<0||next>1000000)throw Error('Adjustment exceeds available stock or stock limit');
  return next;
}
