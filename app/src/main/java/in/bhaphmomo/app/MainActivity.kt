package com.bhaphmomo.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

private val Red = Color(0xFFB93624)
private val Cream = Color(0xFFFFF8EF)
private val Ink = Color(0xFF261713)
private val io = Executors.newSingleThreadExecutor()
private val main = Handler(Looper.getMainLooper())

data class Food(val name: String, val price: Int?)
private val menu = listOf(
    Food("Steamed Momo",80), Food("Jhol Momo",120), Food("Fried Momo",90),
    Food("Kurkure Momo",150), Food("Paneer Momo",100), Food("Cheese Corn Momo",null),
    Food("Afghani Momo",180), Food("Tandoori Momo",180), Food("Chicken Momo",180),
    Food("Chocolate Momo",180), Food("Paneer Chowmein",130), Food("Paneer Chilli",140),
    Food("Spring Roll",100)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { BhaphApp() } }
}

private fun apiError(raw:String, code:Int):String {
    return try {
        val obj=JSONObject(raw.ifBlank { "{}" })
        listOf("msg","message","error_description","error").firstNotNullOfOrNull { key ->
            obj.optString(key).takeIf { it.isNotBlank() && it != "null" }
        } ?: "Server returned HTTP $code. Please try again."
    } catch (_:Exception) {
        "Server returned HTTP $code. Please try again."
    }
}

private fun api(path:String, method:String, body:String?=null, token:String?=null):Pair<Int,String>{
    val c=URL(BuildConfig.SUPABASE_URL+path).openConnection() as HttpURLConnection
    try {
        c.requestMethod=method; c.connectTimeout=15000; c.readTimeout=15000
        c.setRequestProperty("apikey",BuildConfig.SUPABASE_KEY)
        c.setRequestProperty("Content-Type","application/json")
        c.setRequestProperty("Accept","application/json")
        if(token!=null)c.setRequestProperty("Authorization","Bearer $token")
        if(body!=null){c.doOutput=true;c.setRequestProperty("Prefer","return=representation");c.outputStream.use{it.write(body.toByteArray())}}
        val code=c.responseCode
        val text=(if(code in 200..299)c.inputStream else c.errorStream)?.bufferedReader()?.use{it.readText()} ?: ""
        return code to text
    } finally { c.disconnect() }
}

@Composable
fun BhaphApp(){
    var email by remember{mutableStateOf("")}; var password by remember{mutableStateOf("")}; var name by remember{mutableStateOf("")}; var phone by remember{mutableStateOf("")}
    var signup by remember{mutableStateOf(false)}; var busy by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("Customer • Admin • Delivery")}
    var token by remember{mutableStateOf<String?>(null)}; var uid by remember{mutableStateOf<String?>(null)}
    var role by remember{mutableStateOf<String?>(null)}; var page by remember{mutableStateOf("Home")}
    var orders by remember{mutableStateOf<List<JSONObject>>(emptyList())}
    var cart by remember{mutableStateOf<Map<String,Int>>(emptyMap())}
    var address by remember{mutableStateOf("")}; var deliveryKm by remember{mutableStateOf("1")}
    var assignId by remember{mutableStateOf("")}
    fun later(block:()->Unit){ main.post(block) }
    fun loadOrders(t:String, r:String, user:String){
        io.execute { try {
            val filter=when(r){"customer"->"customer_id=eq.$user";"delivery"->"assigned_delivery_person_id=eq.$user";else->"select=*&order=created_at.desc"}
            val path=if(r=="admin")"/rest/v1/orders?select=*&order=created_at.desc" else "/rest/v1/orders?select=*&$filter&order=created_at.desc"
            val (code,raw)=api(path,"GET",token=t)
            if(code !in 200..299)throw Exception("Orders could not load ($code)")
            val arr=JSONArray(raw); val list=(0 until arr.length()).map{arr.getJSONObject(it)}
            later{orders=list}
        }catch(e:Exception){later{note=e.message?:"Could not load orders"}} }
    }
    MaterialTheme(colorScheme=lightColorScheme(primary=Red,background=Cream,surface=Color.White)){
        if(role==null){
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF351710),Color(0xFF8D2D20),Cream))).padding(20.dp),contentAlignment=Alignment.Center){
                Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
                    Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Text("♨",fontSize=42.sp,color=Red); Text("Bhaph Momo & Foods",fontSize=26.sp,fontWeight=FontWeight.Black,color=Ink)
                        Text(if(signup)"Create customer account" else "Secure sign in",color=Color.Gray)
                        if(signup) OutlinedTextField(name,{name=it},label={Text("Full name")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(email,{email=it},label={Text("Email")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),singleLine=true)
                        OutlinedTextField(password,{password=it},label={Text("Password")},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),singleLine=true)
                        Button(onClick={
                            if(email.isBlank()||password.length<6||(signup&&name.isBlank())){note="Enter valid details. Password must have at least 6 characters.";return@Button}
                            busy=true;note="Connecting securely…"
                            io.execute{try{
                                val data=JSONObject().put("email",email.trim().lowercase()).put("password",password)
                                if(signup)data.put("data",JSONObject().put("full_name",name.trim()))
                                val (code,raw)=api(if(signup)"/auth/v1/signup" else "/auth/v1/token?grant_type=password","POST",data.toString())
                                val obj=JSONObject(raw.ifBlank{"{}"})
                                if(code !in 200..299)throw Exception(apiError(raw,code))
                                val t=obj.optString("access_token");val u=obj.optJSONObject("user")?:JSONObject()
                                if(t.isBlank())throw Exception("Email confirmation may be required. Confirm your email, then sign in.")
                                val id=u.optString("id")
                                val (rc,rr)=api("/rest/v1/user_roles?select=role&user_id=eq.$id","GET",token=t)
                                val a=if(rc in 200..299) JSONArray(rr) else JSONArray()
                                val assigned=if(a.length()>0)a.getJSONObject(0).optString("role","customer") else "customer"
                                val statusNote=if(rc in 200..299) "Signed in securely" else "Signed in as customer. Role check unavailable; admin/delivery access is disabled."
                                later{token=t;uid=id;role=assigned;page="Home";note=statusNote;busy=false}
                            }catch(e:Exception){later{note=e.message?:"Sign in failed";busy=false}}}
                        },Modifier.fillMaxWidth().height(48.dp),enabled=!busy){Text(if(busy)"Please wait…" else if(signup)"Create account" else "Sign in")}
                        TextButton(onClick={signup=!signup;note=if(signup)"Create a customer account" else "Sign in"}){Text(if(signup)"Already registered? Sign in" else "New customer? Create account")}
                        Text(note,fontSize=12.sp,color=Color.Gray)
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().background(Cream)){
                Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF351710),Color(0xFF8D2D20)))).padding(18.dp)){
                    Text("♨ Bhaph Momo & Foods",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Black)
                    Text("Signed in • ${role!!.uppercase()}",color=Color(0xFFFFD0A8),fontSize=12.sp)
                }
                Row(Modifier.fillMaxWidth().padding(8.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    val tabs=if(role=="customer")listOf("Home","Cart","Orders") else if(role=="admin")listOf("Orders","Store") else listOf("Deliveries")
                    tabs.forEach{tab->FilterChip(selected=page==tab,onClick={page=tab;if(tab=="Orders"||tab=="Deliveries")loadOrders(token!!,role!!,uid!!)},label={Text(tab)})}
                    Spacer(Modifier.weight(1f));TextButton(onClick={role=null;token=null;uid=null;cart=emptyMap();note="Signed out"}){Text("Logout")}
                }
                when {
                    role=="customer" && page=="Home" -> LazyColumn(Modifier.weight(1f).padding(horizontal=14.dp)){
                        item{Text("Freshly steamed, just for you",fontSize=21.sp,fontWeight=FontWeight.Bold,color=Ink);Text("Menu • Prices in INR",color=Color.Gray)}
                        items(menu){food->Card(Modifier.fillMaxWidth().padding(vertical=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
                            Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){Text(food.name,fontWeight=FontWeight.Bold);Text(food.price?.let{"₹$it"}?:"Price on request",color=Red)}
                                if(food.price!=null)Button(onClick={cart=cart+(food.name to ((cart[food.name]?:0)+1))}){Text("Add")}
                            }
                        }}
                    }
                    role=="customer" && page=="Cart" -> Column(Modifier.weight(1f).padding(16.dp)){
                        Text("Your cart",fontSize=22.sp,fontWeight=FontWeight.Bold)
                        cart.forEach{(n,q)->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("$n × $q");Text("₹${menu.first{it.name==n}.price!!*q}")}}
                        val subtotal=cart.entries.sumOf{(n,q)->menu.first{it.name==n}.price!!*q}
                        Text("Subtotal: ₹$subtotal",fontWeight=FontWeight.Bold)
                        OutlinedTextField(phone,{phone=it},label={Text("Contact phone")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone))
                        OutlinedTextField(address,{address=it},label={Text("Delivery address")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(deliveryKm,{deliveryKm=it},label={Text("Road distance (km, confirm with shop)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        Button(onClick={
                            val km=deliveryKm.toDoubleOrNull()
                            if(cart.isEmpty()||address.length<5||phone.filter{it.isDigit()}.length !in 8..15||km==null||km<=0||km>10){note="Add items, valid phone, address and delivery distance up to 10 km.";return@Button}
                            val charge=if(km<=5)35 else if(km<=10)45 else 45
                            val itemsJson=JSONArray();cart.forEach{(n,q)->itemsJson.put(JSONObject().put("name",n).put("quantity",q).put("price",menu.first{it.name==n}.price))}
                            val body=JSONObject().put("customer_id",uid).put("customer_name",email.substringBefore("@")).put("phone",phone.filter{it.isDigit()}).put("address",address).put("items",itemsJson).put("subtotal",subtotal).put("delivery_charge",charge).put("delivery_km",km).put("delivery_boy_pay",0).put("total",subtotal+charge).put("status","New").put("notes","Placed from Android app")
                            busy=true
                            io.execute{try{val(code,raw)=api("/rest/v1/orders","POST",body.toString(),token);if(code !in 200..299)throw Exception("Order failed: $raw");later{cart=emptyMap();busy=false;note="Order placed!";page="Orders";loadOrders(token!!,role!!,uid!!)}}catch(e:Exception){later{busy=false;note=e.message?:"Order failed"}}}
                        },enabled=!busy&&cart.isNotEmpty()){Text(if(busy)"Placing…" else "Place order")}
                        Text(note,color=Color.Gray,fontSize=12.sp)
                    }
                    (role=="customer"&&page=="Orders")||(role=="admin"&&page=="Orders")||(role=="delivery"&&page=="Deliveries")->LazyColumn(Modifier.weight(1f).padding(14.dp)){
                        item{Text(if(role=="delivery")"My assigned deliveries" else "Orders",fontSize=22.sp,fontWeight=FontWeight.Bold)}
                        items(orders){o->Card(Modifier.fillMaxWidth().padding(vertical=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
                            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                Text("Order ${o.optString("id").take(8)} • ₹${o.optInt("total")}",fontWeight=FontWeight.Bold)
                                Text("Status: ${o.optString("status")}")
                                Text(o.optString("address"),fontSize=12.sp,color=Color.Gray)
                                if(role!="customer"){
                                    var newStatus by remember(o.optString("id")){mutableStateOf(o.optString("status"))}
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        var expanded by remember{mutableStateOf(false)}
                                        Box{TextButton(onClick={expanded=true}){Text(newStatus)};DropdownMenu(expanded,{expanded=false}){listOf("Accepted","Preparing","Ready","Completed","Cancelled").forEach{DropdownMenuItem(text={Text(it)},onClick={newStatus=it;expanded=false})}}}
                                        Button(onClick={io.execute{try{val payload=JSONObject().put("status",newStatus);val(code,_)=api("/rest/v1/orders?id=eq.${o.optString("id")}","PATCH",payload.toString(),token);if(code !in 200..299)throw Exception("Update failed");loadOrders(token!!,role!!,uid!!)}catch(e:Exception){later{note=e.message?:"Update failed"}}}}){Text("Update")}
                                    }
                                    if(role=="admin"){
                                        OutlinedTextField(assignId,{assignId=it},label={Text("Delivery person's account UUID")},modifier=Modifier.fillMaxWidth())
                                        TextButton(onClick={io.execute{try{val payload=JSONObject().put("assigned_delivery_person_id",assignId.trim());val(code,_)=api("/rest/v1/orders?id=eq.${o.optString("id")}","PATCH",payload.toString(),token);if(code !in 200..299)throw Exception("Assignment failed");loadOrders(token!!,role!!,uid!!)}catch(e:Exception){later{note=e.message?:"Assignment failed"}}}}){Text("Assign delivery person")}
                                    }
                                }
                            }
                        }}
                        item{Text(note,color=Color.Gray,fontSize=12.sp)}
                    }
                    role=="admin"&&page=="Store"->Column(Modifier.padding(18.dp)){
                        Text("Store controls",fontSize=22.sp,fontWeight=FontWeight.Bold)
                        Text("Admin account verified. Opening hours, menu availability and pricing controls are planned for the next update.")
                        Button(onClick={page="Orders";loadOrders(token!!,role!!,uid!!)}){Text("Manage orders")}
                    }
                }
            }
        }
    }
}
