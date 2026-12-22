package com.shopflow.mobile.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.shopflow.mobile.data.OutboxEntity
import com.shopflow.mobile.domain.*
import java.text.NumberFormat
import java.util.Locale
private val Green=Color(0xFF236B4F)
private val Dark=Color(0xFF17382D)
private val Pale=Color(0xFFF2F6F2)
private val Muted=Color(0xFF64786B)
private val Red=Color(0xFFB54742)
private val Amber=Color(0xFF9B681F)
private val money=NumberFormat.getCurrencyInstance(Locale("en","IN"))
@Composable fun ShopFlow(vm:ShopViewModel=hiltViewModel()){
    MaterialTheme(colorScheme=lightColorScheme(primary=Green,onPrimary=Color.White,background=Pale,surface=Color.White,onSurface=Dark,secondary=Green)){
        val session by vm.session.collectAsStateWithLifecycle()
        val busy by vm.busy.collectAsStateWithLifecycle()
        val message by vm.message.collectAsStateWithLifecycle()
        val snackbar=remember{SnackbarHostState()}
        LaunchedEffect(message){message?.let{snackbar.showSnackbar(it);vm.dismiss()}}
        Scaffold(snackbarHost={SnackbarHost(snackbar)}){ padding ->
            Box(Modifier.fillMaxSize().padding(padding)){
                if(session==null)LoginScreen(busy,vm::login)
                else key(session!!.user.id){Workspace(session!!.user,vm)}
            }
        }
    }
}
@Composable private fun LoginScreen(busy:Boolean,submit:(String,String)->Unit){
    var email by remember{mutableStateOf("")};var password by remember{mutableStateOf("")}
    Column(Modifier.fillMaxSize().background(Pale).padding(24.dp),verticalArrangement=Arrangement.Center){
        Brand();Spacer(Modifier.height(34.dp));Text("Know your stock.",fontSize=35.sp,fontWeight=FontWeight.Bold,color=Dark)
        Text("Sign in to your inventory workspace.",color=Muted);Spacer(Modifier.height(24.dp))
        OutlinedTextField(email,{email=it},label={Text("Email address")},singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password,{password=it},label={Text("Password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
        Spacer(Modifier.height(18.dp))
        Button(onClick={submit(email,password)},enabled=!busy&&email.isNotBlank()&&password.isNotBlank(),modifier=Modifier.fillMaxWidth().height(50.dp),shape=RoundedCornerShape(12.dp)){
            Text(if(busy)"Signing in…" else "Sign in")
        }
        Text("Use the account created by your store administrator.",style=MaterialTheme.typography.bodySmall,color=Muted,modifier=Modifier.padding(top=16.dp))
    }
}
@Composable private fun Brand(){Row(verticalAlignment=Alignment.CenterVertically){Surface(color=Green,shape=RoundedCornerShape(12.dp)){Icon(Icons.Default.List,null,tint=Color.White,modifier=Modifier.padding(9.dp).size(25.dp))};Spacer(Modifier.width(9.dp));Text("shopflow",fontSize=27.sp,fontWeight=FontWeight.ExtraBold,color=Dark)}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Workspace(user:User,vm:ShopViewModel){
    val products by vm.products.collectAsStateWithLifecycle()
    val outbox by vm.outbox.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val nav=rememberNavController()
    val route=nav.currentBackStackEntryAsState().value?.destination?.route
    val active=products.filter{it.active}
    val pending=outbox.count{it.state=="PENDING"}
    val failed=outbox.count{it.state=="FAILED"}
    val tabs=listOf("home" to "Overview","products" to "Products","sync" to "Sync","activity" to "Activity")
    Scaffold(
        topBar={TopAppBar(title={Brand()},actions={IconButton(onClick=vm::refresh,enabled=!busy){Icon(Icons.Default.Refresh,"Refresh")};IconButton(onClick=vm::logout){Icon(Icons.Default.ExitToApp,"Sign out")}},colors=TopAppBarDefaults.topAppBarColors(containerColor=Pale))},
        bottomBar={NavigationBar(containerColor=Color.White){tabs.forEachIndexed{i,(path,label)-> NavigationBarItem(selected=route==path, onClick={nav.navigate(path){popUpTo("home"){saveState=true};launchSingleTop=true;restoreState=true}}, icon={Icon(when(i){0->Icons.Default.Home;1->Icons.Default.List;2->Icons.Default.Refresh;else->Icons.Default.DateRange},label)},label={Text(if(path=="sync"&&pending+failed>0)"Sync (${pending+failed})" else label)})}}}
    ){pad->NavHost(nav,startDestination="home",modifier=Modifier.padding(pad).background(Pale)){
        composable("home"){OverviewScreen(user,active,pending,failed,{nav.navigate("products")},{nav.navigate("sync")})}
        composable("products"){ProductsScreen(active,outbox,busy){nav.navigate("adjust/${it.id}")}}
        composable("sync"){SyncScreen(outbox,vm::retry,vm::discard)}
        composable("activity"){LaunchedEffect(Unit){vm.history()};HistoryScreen(history,busy,vm::history)}
        composable("adjust/{id}") { entry ->
            val product=products.find{it.id==entry.arguments?.getString("id")}
            if(product==null)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Refresh the catalog to find this product.")}
            else AdjustmentScreen(product,outbox.filter{it.productId==product.id&&it.state=="PENDING"}.sumOf{it.delta},busy,{nav.popBackStack()}){k,u,r->vm.adjust(product,k,u,r){nav.popBackStack()}}
        }
    }}
}
@Composable private fun SectionTitle(title:String,sub:String){Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=Dark);Text(sub,color=Muted,style=MaterialTheme.typography.bodyMedium);Spacer(Modifier.height(15.dp))}
@Composable private fun OverviewScreen(user:User,products:List<Product>,pending:Int,failed:Int,onProducts:()->Unit,onSync:()->Unit){
    val low=products.filter{it.stockQuantity<=it.reorderLevel}.sortedBy{it.stockQuantity}
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=22.dp,top=8.dp)){
        item{SectionTitle("Store overview","Welcome, ${user.displayName}.")}
        item{Card(colors=CardDefaults.cardColors(containerColor=Dark),shape=RoundedCornerShape(19.dp)){Column(Modifier.fillMaxWidth().padding(21.dp)){Text("Confirmed inventory value",color=Color(0xFFBEDCC9));Text(money.format(products.sumOf{it.price*it.stockQuantity}),fontSize=34.sp,fontWeight=FontWeight.Bold,color=Color.White);Spacer(Modifier.height(12.dp));Text("${products.size} active products · ${products.sumOf{it.stockQuantity.toLong()}} units",color=Color(0xFFBFD8C8))}}}
        item{Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){MetricCard("Low stock",low.size.toString(),Amber,Modifier.weight(1f));MetricCard("Pending sync",pending.toString(),Green,Modifier.weight(1f))}}
        if(pending+failed>0)item{Card(onClick=onSync,colors=CardDefaults.cardColors(containerColor=Color(0xFFE4F0E6))){Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Refresh,null,tint=Green);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Synchronization",fontWeight=FontWeight.Bold);Text("$pending pending · $failed rejected",color=Muted)};Icon(Icons.Default.KeyboardArrowRight,null)}}}
        item{Row(verticalAlignment=Alignment.CenterVertically){Text("Reorder watchlist",fontWeight=FontWeight.Bold,fontSize=19.sp,modifier=Modifier.weight(1f));TextButton(onClick=onProducts){Text("View catalog")}}}
        items(low.take(6),key={it.id}){ProductRow(it,0,onProducts)}
        if(low.isEmpty())item{Text("No confirmed low-stock products. Refresh to fetch the latest catalog.",color=Muted)}
    }
}
@Composable private fun MetricCard(label:String,value:String,tint:Color,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(14.dp)){Column(Modifier.padding(16.dp)){Text(label,color=Muted,fontSize=13.sp);Text(value,fontSize=30.sp,fontWeight=FontWeight.Bold,color=tint)}}}
@Composable private fun ProductsScreen(products:List<Product>,outbox:List<OutboxEntity>,busy:Boolean,onProduct:(Product)->Unit){
    var query by remember{mutableStateOf("")};var lowOnly by remember{mutableStateOf(false)}
    val filtered=products.filter{(it.name.contains(query,true)||it.sku.contains(query,true))&&(!lowOnly||it.stockQuantity<=it.reorderLevel)}
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp)){
        SectionTitle("Products","Confirmed server stock with queued changes.")
        OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),leadingIcon={Icon(Icons.Default.Search,null)},placeholder={Text("Search product or SKU")},singleLine=true,shape=RoundedCornerShape(12.dp))
        Row(verticalAlignment=Alignment.CenterVertically){FilterChip(selected=!lowOnly,onClick={lowOnly=false},label={Text("All products")});Spacer(Modifier.width(8.dp));FilterChip(selected=lowOnly,onClick={lowOnly=true},label={Text("Needs reorder")})}
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=10.dp)){
            items(filtered,key={it.id}){p->ProductRow(p,outbox.filter{it.productId==p.id&&it.state=="PENDING"}.sumOf{it.delta}){onProduct(p)}}
            if(filtered.isEmpty())item{Text("No products found. Refresh the catalog while connected.",color=Muted,modifier=Modifier.padding(12.dp))}
        }
    }
}
@Composable private fun ProductRow(p:Product,pending:Int,onClick:()->Unit){
    Card(onClick=onClick,modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(13.dp)){
        Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
            Surface(color=Color(0xFFE6F1E7),shape=RoundedCornerShape(10.dp)){Icon(Icons.Default.List,null,tint=Green,modifier=Modifier.padding(11.dp).size(21.dp))}
            Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.SemiBold);Text(p.sku+" · "+money.format(p.price),color=Muted,fontSize=12.sp);if(pending!=0)Text("Queued: ${if(pending>0)"+" else ""}$pending",color=Green,fontSize=12.sp)}
            Column(horizontalAlignment=Alignment.End){Text(p.stockQuantity.toString(),fontSize=21.sp,fontWeight=FontWeight.Bold,color=if(p.stockQuantity==0)Red else Dark);Text(if(p.stockQuantity<=p.reorderLevel)"Low stock" else "In stock",fontSize=11.sp,color=if(p.stockQuantity<=p.reorderLevel)Amber else Green)}
        }
    }
}
@Composable private fun AdjustmentScreen(p:Product,pending:Int,busy:Boolean,onBack:()->Unit,onSubmit:(Kind,Int,String)->Unit){
    var kind by remember{mutableStateOf(Kind.RESTOCK)};var qty by remember{mutableStateOf("")};var reason by remember{mutableStateOf("")}
    val units=qty.toIntOrNull()
    val delta=units?.let{runCatching{StockRules.delta(kind,it)}.getOrNull()}
    val valid=delta!=null&&reason.isNotBlank()&&p.stockQuantity.toLong()+pending+delta in 0L..1_000_000L
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=25.dp)){
        item{TextButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null);Text(" Back to products")};SectionTitle("Adjust stock",p.name+" · "+p.sku)}
        item{Card(colors=CardDefaults.cardColors(containerColor=Dark),shape=RoundedCornerShape(15.dp)){Column(Modifier.fillMaxWidth().padding(20.dp)){Text("Confirmed stock",color=Color(0xFFD0E5D5));Text(p.stockQuantity.toString(),fontSize=34.sp,fontWeight=FontWeight.Bold,color=Color.White);Text("Queued change: $pending · projected: ${p.stockQuantity+pending+(delta?:0)}",color=Color(0xFFD0E5D5))}}}
        item{Text("Movement type",fontWeight=FontWeight.SemiBold);Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Kind.entries.forEach{k->FilterChip(selected=k==kind,onClick={kind=k},label={Text(k.name.lowercase().replaceFirstChar{it.uppercase()})})}}}
        item{OutlinedTextField(qty,{qty=it},label={Text(if(kind==Kind.CORRECTION)"Signed change (+ / −)" else "Units")},keyboardOptions=KeyboardOptions(keyboardType=if(kind==Kind.CORRECTION)KeyboardType.Text else KeyboardType.Number),modifier=Modifier.fillMaxWidth(),singleLine=true)}
        item{OutlinedTextField(reason,{if(it.length<=240)reason=it},label={Text("Reason")},modifier=Modifier.fillMaxWidth(),minLines=2)}
        item{Text("The change is saved locally first. It is confirmed only when the server accepts it.",color=Muted,fontSize=13.sp)}
        item{Button(onClick={units?.let{onSubmit(kind,it,reason)}},enabled=valid&&!busy,modifier=Modifier.fillMaxWidth().height(49.dp),shape=RoundedCornerShape(12.dp)){Text(if(busy)"Saving…" else "Queue adjustment")}}
    }
}
@Composable private fun SyncScreen(outbox:List<OutboxEntity>,retry:()->Unit,discard:(String)->Unit){
    var confirm by remember{mutableStateOf<OutboxEntity?>(null)}
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp)){
        SectionTitle("Sync queue","Pending changes survive app restarts.")
        Button(onClick=retry,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Refresh,null);Text(" Schedule synchronization")}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=14.dp)){
            items(outbox,key={it.operationId}){item->Card(colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.fillMaxWidth().padding(14.dp)){Row{Text(item.productName,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text(item.state,color=if(item.state=="FAILED")Red else Amber,fontSize=12.sp)};Text("${item.kind} · ${if(item.delta>0)"+" else ""}${item.delta} units",color=Muted);Text(item.reason,fontSize=13.sp);item.error?.let{Text(it,color=Red,fontSize=12.sp)};if(item.state=="FAILED")TextButton(onClick={confirm=item}){Text("Discard rejected change")}}}}
            if(outbox.isEmpty())item{Text("Queue is empty. All locally queued operations have been processed.",color=Muted,modifier=Modifier.padding(10.dp))}
        }
    }
    confirm?.let{item->AlertDialog(onDismissRequest={confirm=null},title={Text("Discard rejected change?")},text={Text("This does not alter server stock. Review the latest catalog and activity first.")},confirmButton={TextButton(onClick={discard(item.operationId);confirm=null}){Text("Discard")}},dismissButton={TextButton(onClick={confirm=null}){Text("Cancel")}})}
}
@Composable private fun HistoryScreen(rows:List<Movement>,busy:Boolean,refresh:()->Unit){
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp)){
        SectionTitle("Stock activity","Latest 30 server-confirmed movements.")
        OutlinedButton(onClick=refresh,enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Refresh activity")}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=12.dp)){
            items(rows,key={it.operationId}){m->Card(colors=CardDefaults.cardColors(containerColor=Color.White)){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(m.productName,fontWeight=FontWeight.Bold);Text(m.kind.name+" · "+m.actor,fontSize=12.sp,color=Muted);Text(m.reason,fontSize=13.sp)};Column(horizontalAlignment=Alignment.End){Text("${if(m.delta>0)"+" else ""}${m.delta}",fontSize=21.sp,fontWeight=FontWeight.Bold,color=if(m.delta>0)Green else Red);Text("After: ${m.quantityAfter}",fontSize=12.sp,color=Muted)}}}}
            if(rows.isEmpty())item{Text("No movements loaded. Connect and refresh.",color=Muted,modifier=Modifier.padding(12.dp))}
        }
    }
}
