import {Adjustment,AdjustmentResult,Dashboard,Movement,Product,ProductInput,Session,User} from './models';
import {demoApi} from './demo';
const root=(import.meta.env.VITE_API_URL??'').replace(/\/$/,'')+'/api/v1';
export async function request<T>(path:string,token?:string,method='GET',body?:unknown):Promise<T>{
 const response=await fetch(root+path,{method,headers:{...(token?{Authorization:'Bearer '+token}:{}),...(body?{'Content-Type':'application/json'}:{})},...(body?{body:JSON.stringify(body)}:{})});
 if(!response.ok){if(response.status===401&&token)window.dispatchEvent(new Event('shopflow:expired'));
  const err=await response.json().catch(()=>({}));throw Error(err.message??(response.status===403?'Permission denied':response.status===401?'Invalid credentials or expired session':'Request failed ('+response.status+')'))}
 return response.json();
}
export const login=(email:string,password:string)=>request<Session>('/auth/login',undefined,'POST',{email,password});
export function api(session:Session){
 const t=session.token;
 return {
  products:async()=>session.demo?demoApi.products():request<Product[]>('/products',t),
  dashboard:async()=>session.demo?demoApi.dashboard():request<Dashboard>('/dashboard',t),
  movements:async(page:number)=>session.demo?demoApi.movements(page):request<Movement[]>('/inventory/movements?page='+page+'&size=30',t),
  users:async()=>session.demo?demoApi.users():request<User[]>('/users',t),
  save:async(input:ProductInput,id?:string)=>session.demo?demoApi.create(input,id):request<Product>('/products'+(id?'/'+id:''),t,id?'PUT':'POST',input),
  adjust:async(a:Adjustment)=>session.demo?demoApi.adjust(a):request<AdjustmentResult>('/inventory/adjustments',t,'POST',a),
  invite:async(input:{email:string;displayName:string;role:User['role'];password:string})=>session.demo?demoApi.invite(input):request<User>('/users',t,'POST',input)
 }
}
