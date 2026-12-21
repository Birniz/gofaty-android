package ma.gofaty.store

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.util.Locale

private val GofatyGreen = Color(0xFF167A52)
private val GofatyDark = Color(0xFF18352A)
private val GofatyCream = Color(0xFFF7F5EF)
private val GofatyMuted = Color(0xFF777D78)

class StoreMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GofatyStoreApp() }
    }
}

private enum class StorePage { MARKET, CART, ACCOUNT }

@Composable
fun GofatyStoreApp() {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var zones by remember { mutableStateOf<List<Zone>>(emptyList()) }
    val basket = remember { mutableStateMapOf<Int, Int>() }
    var page by remember { mutableStateOf(StorePage.MARKET) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var marketError by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var zoneId by remember { mutableIntStateOf(0) }
    var showZones by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun loadMarket() {
        scope.launch {
            loading = true
            marketError = ""
            try {
                val api = ApiClient.api
                val loadedProducts = api.products()
                val loadedCategories = api.categories()
                val loadedZones = api.zones()
                products = loadedProducts
                categories = loadedCategories
                zones = loadedZones
            } catch (e: Exception) {
                marketError = "Le serveur Gofaty n'est pas encore disponible. Vous pouvez parcourir l'application et réessayer plus tard."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { loadMarket() }

    val visibleProducts = products.filter { p ->
        val textMatches = search.isBlank() || p.name.contains(search, true) || (p.category ?: "").contains(search, true)
        val categoryMatches = selectedCategory == null || p.category.equals(selectedCategory, true)
        textMatches && categoryMatches
    }
    val basketProducts = products.filter { (basket[it.id] ?: 0) > 0 }
    val basketCount = basket.values.sum()
    val subtotal = basketProducts.sumOf { it.price * (basket[it.id] ?: 0) }

    MaterialTheme(colorScheme = lightColorScheme(primary = GofatyGreen, secondary = Color(0xFFE59B42), background = GofatyCream, surface = Color.White)) {
        Scaffold(
            containerColor = GofatyCream,
            topBar = {
                Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text("gofaty.ma", color = GofatyGreen, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Le marché, simplement.", color = GofatyDark, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Livraison · ${zones.firstOrNull { it.id == zoneId }?.name ?: "Casablanca · Choisir une zone"}",
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GofatyCream).clickable { showZones = true }.padding(11.dp),
                        color = GofatyGreen,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(selected = page == StorePage.MARKET, onClick = { page = StorePage.MARKET }, icon = { Text("⌂", fontSize = 20.sp) }, label = { Text("Marché") })
                    NavigationBarItem(selected = page == StorePage.CART, onClick = { page = StorePage.CART }, icon = { BadgedBox(badge = { if (basketCount > 0) Badge { Text(basketCount.toString()) } }) { Icon(Icons.Default.ShoppingBasket, contentDescription = "Panier") } }, label = { Text("Panier") })
                    NavigationBarItem(selected = page == StorePage.ACCOUNT, onClick = { page = StorePage.ACCOUNT }, icon = { Icon(Icons.Default.Person, contentDescription = "Compte") }, label = { Text("Compte") })
                }
            }
        ) { padding ->
            when (page) {
                StorePage.MARKET -> {
                    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Column(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFE6F0E9)).padding(18.dp)) {
                                Text("LE BON MARCHÉ, PRÈS DE CHEZ VOUS", color = GofatyDark, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(5.dp))
                                Text("Frais, simple et marocain.", color = GofatyGreen, fontSize = 13.sp)
                            }
                        }
                        item {
                            OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true, placeholder = { Text("Rechercher un produit…") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Rechercher") }, shape = RoundedCornerShape(13.dp))
                        }
                        if (categories.isNotEmpty()) {
                            item {
                                Text("Catégories", modifier = Modifier.padding(horizontal = 16.dp), color = GofatyDark, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { selectedCategory = null }) { Text("Tout") }
                                    categories.take(4).forEach { category ->
                                        TextButton(onClick = { selectedCategory = if (selectedCategory == category.name) null else category.name }) { Text(category.name, maxLines = 1) }
                                    }
                                }
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Notre sélection", modifier = Modifier.weight(1f), color = GofatyDark, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { loadMarket() }, enabled = !loading) { Text("Actualiser") }
                            }
                        }
                        if (marketError.isNotBlank()) item {
                            Text(marketError, Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF0DD)).padding(12.dp), color = GofatyDark, fontSize = 12.sp)
                        }
                        if (loading && products.isEmpty()) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                        else if (visibleProducts.isEmpty()) item {
                            Column(Modifier.padding(24.dp)) {
                                Text(if (marketError.isBlank()) "Votre marché se prépare" else "Connexion en attente", color = GofatyDark, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text(if (marketError.isBlank()) "Les produits et les prix apparaîtront ici dès que le serveur sera connecté." else "Réessayez lorsque votre serveur sera prêt.", color = GofatyMuted, fontSize = 13.sp)
                            }
                        } else items(visibleProducts, key = { it.id }) { product ->
                            ProductRow(product, basket[product.id] ?: 0, onAdd = { basket[product.id] = (basket[product.id] ?: 0) + 1 }, onRemove = { val n = (basket[product.id] ?: 0) - 1; if (n <= 0) basket.remove(product.id) else basket[product.id] = n })
                        }
                    }
                }
                StorePage.CART -> {
                    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("Votre panier", color = GofatyDark, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
                        if (basketProducts.isEmpty()) item { Text("Votre panier est vide. Ajoutez vos produits depuis le Marché.", color = GofatyMuted) }
                        items(basketProducts, key = { it.id }) { product ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(product.name, color = GofatyDark, fontWeight = FontWeight.SemiBold); Text("${product.price} DH · Qté ${basket[product.id] ?: 0}", color = GofatyGreen, fontSize = 12.sp) }
                                    TextButton(onClick = { val n = (basket[product.id] ?: 0) - 1; if (n <= 0) basket.remove(product.id) else basket[product.id] = n }) { Text("−") }
                                    TextButton(onClick = { basket[product.id] = (basket[product.id] ?: 0) + 1 }) { Text("+") }
                                }
                            }
                        }
                        if (basketProducts.isNotEmpty()) {
                            item { Text("Informations de livraison", color = GofatyDark, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                            item { OutlinedTextField(customerName, { customerName = it }, Modifier.fillMaxWidth(), label = { Text("Nom complet") }, singleLine = true) }
                            item { OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Téléphone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true) }
                            item { OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Adresse de livraison") }, minLines = 2) }
                            item { OutlinedButton(onClick = { showZones = true }, Modifier.fillMaxWidth()) { Text(zones.firstOrNull { it.id == zoneId }?.name ?: "Choisir une zone") } }
                            item { Text("Sous-total : ${String.format(Locale.US, "%.2f", subtotal)} DH", color = GofatyGreen, fontWeight = FontWeight.Bold) }
                            item {
                                Button(onClick = {
                                    scope.launch {
                                        loading = true
                                        message = ""
                                        try {
                                            val result = ApiClient.api.createOrder(CheckoutBody(customer_name = customerName.trim(), phone = phone.trim(), zone_id = zoneId, address = address.trim(), items = basket.map { BasketLine(it.key, it.value) }))
                                            message = "Commande ${result.order_ref ?: "créée"} · Total ${result.total ?: subtotal} DH"
                                            basket.clear()
                                        } catch (e: Exception) { message = e.message ?: "Commande impossible. Vérifiez la connexion." }
                                        finally { loading = false }
                                    }
                                }, enabled = !loading && basketProducts.isNotEmpty() && customerName.isNotBlank() && phone.isNotBlank() && address.trim().length >= 5 && zoneId > 0, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Envoi…" else "Confirmer ma commande") }
                            }
                            if (message.isNotBlank()) item { Text(message, color = GofatyGreen, fontSize = 12.sp) }
                        }
                    }
                }
                StorePage.ACCOUNT -> {
                    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bienvenue chez Gofaty", color = GofatyDark, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("Connectez-vous pour retrouver vos commandes.", color = GofatyMuted, fontSize = 13.sp)
                        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Téléphone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Mot de passe") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        Button(onClick = {
                            scope.launch {
                                try { ApiClient.api.customerLogin(LoginBody(phone.trim(), password)); message = "Connexion réussie. Bienvenue chez Gofaty !" }
                                catch (_: Exception) { message = "Connexion indisponible. Vérifiez vos identifiants et votre connexion." }
                            }
                        }, enabled = phone.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Se connecter") }
                        if (message.isNotBlank()) Text(message, color = GofatyGreen, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Aide : Hello@gofaty.ma · +212 609 013 603", color = GofatyMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        if (showZones) {
            AlertDialog(
                onDismissRequest = { showZones = false },
                title = { Text("Zone de livraison") },
                text = {
                    if (zones.isEmpty()) Text("Les zones seront affichées lorsque le serveur sera connecté.")
                    else Column {
                        zones.forEach { zone ->
                            TextButton(onClick = { zoneId = zone.id; showZones = false }, modifier = Modifier.fillMaxWidth()) {
                                Text("${zone.name} · ${zone.delivery_fee} DH", modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showZones = false }) { Text("Fermer") } }
            )
        }
    }
}

@Composable
private fun ProductRow(product: Product, quantity: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!product.image_url.isNullOrBlank()) {
                AsyncImage(model = product.image_url, contentDescription = product.name, modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)))
            } else {
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(GofatyCream), contentAlignment = Alignment.Center) { Text(product.emoji ?: "🛒", fontSize = 28.sp) }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(product.category ?: "Sélection Gofaty", color = GofatyMuted, fontSize = 10.sp)
                Text(product.name, color = GofatyDark, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("${product.price} DH", color = GofatyGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (quantity == 0) Button(onClick = onAdd, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text("Ajouter") }
            else Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onRemove) { Text("−") }
                Text(quantity.toString(), color = GofatyDark, fontWeight = FontWeight.Bold)
                TextButton(onClick = onAdd) { Text("+") }
            }
        }
    }
}

