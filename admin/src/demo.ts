import {Adjustment,AdjustmentResult,adjustmentQuantity,calculateDashboard,Movement,Product,ProductInput,Session,User} from './models';
const admin:User={id:'1',email:'demo@shopflow.test',displayName:'Alex Morgan',role:'ADMIN'};
const staff:User={id:'2',email:'staff@shopflow.test',displayName:'Jamie Lee',role:'STAFF'};
const ago=(hours:number)=>new Date(Date.now()-hours*3600000).toISOString();
const seeds:[string,string,string,number,number,number][]=[
 ['DAI-101','Amul Butter 100g','Dairy',66,25,8],['DAI-102','Toned Milk 500ml','Dairy',30,0,10],['BAK-103','Whole Wheat Bread','Bakery',45,15,8],
 ['GRO-104','Basmati Rice 1kg','Grocery',120,50,10],['GRO-105','White Sugar 1kg','Grocery',55,0,8],['BEV-106','Cold Brew Coffee','Beverages',110,18,6],
 ['GRO-107','Toor Dal 1kg','Grocery',148,6,10],['BEV-108','Orange Juice 1L','Beverages',99,32,8],['SNK-109','Roasted Cashews 200g','Snacks',220,12,5],
 ['BAK-110','Butter Croissant','Bakery',65,4,8],['DAI-111','Greek Yogurt 150g','Dairy',75,23,6],['SNK-112','Dark Chocolate 80g','Snacks',130,36,8],
 ['GRO-113','Olive Oil 500ml','Grocery',499,9,4],['SNK-114','Oat Biscuits','Snacks',79,27,8]];
interface State {products:Product[];movements:Movement[];users:User[]}
const key='shopflow-demo-v1';
function initial():State{
 const products=seeds.map(([sku,name,category,price,stockQuantity,reorderLevel],i)=>({id:'demo-'+i,sku,name,category,price,stockQuantity,reorderLevel,active:true,updatedAt:ago(i),version:0}));
 const examples:[number,number,Movement['kind'],string][]=[[3,30,'RESTOCK','Supplier delivery'],[0,-3,'SALE','Counter sale'],[5,-2,'SALE','Counter sale'],[1,-4,'SALE','Final units sold'],[6,-1,'CORRECTION','Cycle count'],[11,20,'RESTOCK','Supplier delivery']];
 const movements=examples.map(([i,delta,kind,reason],n)=>({operationId:'seed-'+n,productId:products[i].id,productName:products[i].name,sku:products[i].sku,actor:n%2?staff.displayName:admin.displayName,delta,kind,reason,quantityAfter:products[i].stockQuantity,createdAt:ago(n*2+0.3)}));
 return {products,movements,users:[admin,staff]};
}
function state():State {try {const s=localStorage.getItem(key);if(s)return JSON.parse(s)}catch{/* use sample data */}return initial()}
function save(s:State){localStorage.setItem(key,JSON.stringify(s))}
export function demoSession():Session{return {token:'demo-only',expiresAt:new Date(Date.now()+86400000).toISOString(),user:admin,demo:true}}
export function demoReset(){localStorage.removeItem(key)}
export const demoApi={
 products:()=>state().products,
 dashboard:()=>{const s=state();return calculateDashboard(s.products,s.movements)},
 movements:(page:number)=>state().movements.slice(page*30,(page+1)*30),
 users:()=>state().users,
 create:(input:ProductInput,id?:string)=>{
  const s=state();const sku=input.sku.trim().toUpperCase();
  if(s.products.some(p=>p.sku===sku&&p.id!==id))throw Error('SKU already exists');
  const old=s.products.find(p=>p.id===id);if(id&&!old)throw Error('Product not found');
  const p:Product={...input,sku,id:id??crypto.randomUUID(),stockQuantity:old?.stockQuantity??0,version:(old?.version??-1)+1,updatedAt:new Date().toISOString()};
  s.products=old?s.products.map(x=>x.id===id?p:x):[...s.products,p];save(s);return p;
 },
 adjust:(a:Adjustment):AdjustmentResult=>{
  const s=state(),p=s.products.find(x=>x.id===a.productId);if(!p)throw Error('Product not found');
  const m=s.movements.find(m=>m.operationId===a.operationId);
  if(m){if(m.productId!==a.productId||m.delta!==a.delta||m.kind!==a.kind||m.reason!==a.reason.trim())throw Error('Operation ID conflicts with another request');return {movement:m,product:p,replayed:true}}
  p.stockQuantity=adjustmentQuantity(p,a);p.version++;p.updatedAt=new Date().toISOString();
  const movement={...a,reason:a.reason.trim(),productName:p.name,sku:p.sku,actor:admin.displayName,quantityAfter:p.stockQuantity,createdAt:p.updatedAt};
  s.movements.unshift(movement);save(s);return {movement,product:p,replayed:false};
 },
 invite:(input:{email:string;displayName:string;role:User['role'];password:string})=>{
  const s=state();if(s.users.some(x=>x.email.toLowerCase()===input.email.toLowerCase()))throw Error('Email already exists');
  const u={id:crypto.randomUUID(),email:input.email,displayName:input.displayName,role:input.role};s.users.push(u);save(s);return u;
 }
};
