package com.example.sahanerede

import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sahanerede.ui.theme.SahaNeredeTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import android.util.Patterns
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect



class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF70D98C),
                    onPrimary = Color(0xFF101712),
                    background = Color (0xFF101712),
                    onBackground = Color(0xFFF0F4F0),
                    surface = Color(0xFF1B2720),
                    onSurface = Color(0xFFF0F4F0),
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf("loading") }
                    var selectedProduct by remember {
                        mutableStateOf<Product?>(null)
                    }
                    var selectedPitch by remember {
                        mutableStateOf<Pitch?>(null)
                    }
                    var cartItems by remember {
                        mutableStateOf<List<CartItem>>(emptyList())
                    }
                    val auth = remember { FirebaseAuth.getInstance() }
                    LaunchedEffect(Unit) {
                        val user = auth.currentUser

                        if (user == null) {
                            currentScreen = "login"
                        } else {
                            val database = FirebaseDatabase.getInstance(
                                "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
                            )

                            database.getReference("users")
                                .child(user.uid)
                                .get()
                                .addOnSuccessListener { snapshot ->

                                    val role = snapshot.child("role")
                                        .getValue(String::class.java)

                                    val isActive = snapshot.child("isActive")
                                        .getValue(Boolean::class.java)

                                    currentScreen = when {
                                        isActive == true && role == "admin" -> "admin"
                                        isActive == true && role == "user" -> "home"

                                        else -> {
                                            auth.signOut()
                                            "login"
                                        }
                                    }
                                }
                                .addOnFailureListener {
                                    auth.signOut()
                                    currentScreen = "login"
                                }
                        }
                    }

                    when (currentScreen) {

                        "login" -> LoginScreen(
                            onRegisterClick = {
                                currentScreen = "register"
                            },
                            onLoginSuccess = { role ->
                                currentScreen = if (role == "admin")
                                    "admin"
                                else
                                    "home"
                            }
                        )
                        "home" -> HomeScreen(
                            onLogout = {
                                cartItems = emptyList()
                                selectedProduct = null
                                selectedPitch = null
                                currentScreen = "login"
                            },
                            onProfileClick = {
                                currentScreen = "profile"
                            },
                            onStoreClick = {
                                currentScreen = "store"
                            },
                            onMyOrdersClick = {
                                currentScreen = "myOrders"
                            },
                            onPitchesClick = {
                                currentScreen = "pitches"
                            },
                            onMyReservationsClick = {
                                currentScreen = "myReservations"
                            }
                        )
                        "myReservations" -> MyReservationsScreen(
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                        "pitches" -> PitchesScreen(
                            onBack = {
                                currentScreen = "home"
                            },
                            onPitchClick = { pitch ->
                                selectedPitch = pitch
                                currentScreen = "pitchDetail"
                            }
                        )
                        "pitchDetail" -> {
                            selectedPitch?.let { pitch ->

                                PitchDetailScreen(
                                    pitch = pitch,
                                    onBack = {
                                        selectedPitch = null
                                        currentScreen = "pitches"
                                    }
                                )
                            }
                        }
                        "myOrders" -> MyOrdersScreen(
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                        "store" -> StoreScreen(
                            onBack = {
                                currentScreen = "home"
                            },
                            onProductClick = { product ->
                                selectedProduct = product
                                currentScreen = "productDetail"
                            },
                            onCartClick = {
                                currentScreen = "cart"
                            },
                            cartCount = cartItems.sumOf {
                                it.quantity
                            }
                        )
                        "cart" -> CartScreen(
                            cartItems = cartItems,
                            onBack = {
                                currentScreen = "store"
                            },
                            onIncrease = { selectedItem ->
                                cartItems = cartItems.map {
                                    if (
                                        it.product.id == selectedItem.product.id &&
                                        it.product.active &&
                                        it.quantity < it.product.stock
                                    ) {
                                        it.copy(quantity = it.quantity + 1)
                                    } else {
                                        it
                                    }
                                }
                            },
                            onDecrease = { selectedItem ->
                                cartItems = cartItems.map {
                                    if (
                                        it.product.id == selectedItem.product.id &&
                                        it.quantity > 1
                                    ) {
                                        it.copy(quantity = it.quantity - 1)
                                    } else {
                                        it
                                    }
                                }
                            },
                            onRemove = { selectedItem ->
                                cartItems = cartItems.filter {
                                    it.product.id != selectedItem.product.id
                                }
                            },
                            onOrderSuccess = {
                                cartItems = emptyList()
                            }

                        )
                        "productDetail" -> {
                            selectedProduct?.let { product ->
                                ProductDetailScreen(
                                    product = product,
                                    cartQuantity = cartItems.find {
                                        it.product.id == product.id
                                    }?.quantity ?: 0,
                                    onBack = {
                                        currentScreen = "store"
                                        selectedProduct = null
                                    },
                                    onAddToCart = { addedProduct ->

                                        val existingItem = cartItems.find {
                                            it.product.id == addedProduct.id
                                        }

                                        if (addedProduct.active &&
                                            addedProduct.stock > 0
                                        ) {
                                            if (existingItem == null) {
                                                cartItems = cartItems + CartItem(
                                                    product = addedProduct,
                                                    quantity = 1
                                                )
                                            } else if (
                                                existingItem.quantity < addedProduct.stock
                                            ) {
                                                cartItems = cartItems.map {
                                                    if (it.product.id == addedProduct.id) {
                                                        it.copy(
                                                            product = addedProduct,
                                                            quantity = it.quantity + 1
                                                        )
                                                    } else {
                                                        it
                                                    }
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        "profile" -> ProfileScreen(
                            onBack = {
                                currentScreen = "home"
                            },
                            onLogout = {
                                cartItems = emptyList()
                                selectedProduct = null
                                currentScreen = "login"

                            },
                        )

                        "admin" -> AdminScreen(
                            onLogout = {
                                currentScreen = "login"
                            },
                            onProfileClick = {
                                currentScreen = "adminProfile"
                            },
                            onAddProductClick = {
                                currentScreen = "addProduct"
                            },
                            onManageProductsClick = {
                                currentScreen = "adminProducts"
                            },
                            onManageUsersClick = {
                                currentScreen = "adminUsers"
                            },
                            onManageOrdersClick = {
                                currentScreen = "adminOrders"
                            }
                        )
                        "adminProducts" -> AdminProductsScreen(
                            onBack = {
                                currentScreen = "admin"
                            }
                        )
                        "adminUsers" -> AdminUsersScreen(
                            onBack = {
                                currentScreen = "admin"
                            }
                        )
                        "adminOrders" -> AdminOrdersScreen(
                            onBack = {
                                currentScreen = "admin"
                            }
                        )
                        "addProduct" -> AddProductScreen(
                            onBack = {
                                currentScreen = "admin"
                            }
                        )
                        "adminProfile" -> ProfileScreen(
                            onBack = {
                                currentScreen = "admin"
                            },
                            onLogout = {
                                currentScreen = "login"
                            }
                        )

                        "register" -> RegisterScreen(
                            onLoginClick = {
                                currentScreen = "login"
                            }
                        )
                        "loading" -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                    }
                }


            }
        }
    }
}

@Composable
fun LoginScreen(
    onRegisterClick: () -> Unit,
    onLoginSuccess: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val auth = remember { FirebaseAuth.getInstance() }
    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(60.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saha",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "Nerede",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "sporun kalbi",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {

                    Text(
                        text = "Tekrar hoş geldin",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-posta") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Şifre") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            if (email.isBlank()) {
                                message = "Lütfen e-posta adresinizi girin."
                            } else if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                                message = "Geçerli bir e-posta adresi girin."
                            } else {
                                auth.setLanguageCode("tr")

                                auth.sendPasswordResetEmail(email.trim())
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            message = "Hesabınız kayıtlıysa sıfırlama bağlantısı gönderildi."
                                        } else {
                                            message = "Şifre sıfırlama işlemi başarısız."
                                        }
                                    }
                            }
                        }
                    ) {
                        Text("Şifremi unuttum")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (email.isBlank() || password.isBlank()) {
                                message = "Lütfen tüm alanları doldurun."
                            } else {
                                message = "Giriş yapılıyor..."

                                auth.signInWithEmailAndPassword(email.trim(), password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {

                                            val uid = task.result?.user?.uid

                                            if (uid != null) {
                                                database.getReference("users")
                                                    .child(uid)
                                                    .get()
                                                    .addOnSuccessListener { snapshot ->

                                                        val role = snapshot.child("role")
                                                            .getValue(String::class.java)

                                                        val isActive = snapshot.child("isActive")
                                                            .getValue(Boolean::class.java)

                                                        when {
                                                            !snapshot.exists() -> {
                                                                auth.signOut()
                                                                message = "Kullanıcı profili bulunamadı."
                                                            }

                                                            isActive != true -> {
                                                                auth.signOut()
                                                                message = "Hesabınız aktif değil."
                                                            }

                                                            role == "admin" -> {
                                                                onLoginSuccess("admin")
                                                            }

                                                            role == "user" -> {
                                                                onLoginSuccess("user")
                                                            }

                                                            else -> {
                                                                auth.signOut()
                                                                message = "Geçersiz kullanıcı rolü."
                                                            }
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        auth.signOut()
                                                        message = "Kullanıcı bilgileri alınamadı."
                                                    }
                                            } else {
                                                auth.signOut()
                                                message = "Kullanıcı kimliği alınamadı."
                                            }
                                        } else {
                                            message = "Giriş başarısız."
                                        }
                                    }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Giriş Yap",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (message.isNotEmpty()) {
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Hesabın yok mu? ",
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "Kayıt ol",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                onRegisterClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

