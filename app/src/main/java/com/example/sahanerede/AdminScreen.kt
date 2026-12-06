package com.example.sahanerede

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import com.google.firebase.auth.FirebaseAuth

@Composable
fun AdminScreen(
    onLogout: () -> Unit,
    onProfileClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onManageProductsClick: () -> Unit,
    onManageUsersClick: () -> Unit,
    onManageOrdersClick: () -> Unit
) {
    Column {
        Text("SahaNerede Yönetim Paneli")
        Button(
            onClick = {
                onAddProductClick()
            }
        ) {
            Text("Yeni Ürün Ekle")
        }
        Button(
            onClick = {
                onManageProductsClick()
            }
        )
        {
            Text("Ürünleri Yönet")
        }
        Button(onClick = { onManageUsersClick() }) {
            Text("Kullanıcıları Yönet")
        }
        Button(onClick = { onManageOrdersClick() }) {
            Text("Siparişleri Yönet")
        }
        Button(
            onClick = {
                onProfileClick()
            }
        ) {
            Text("Profilim")
        }
        Button(
            onClick = {
                FirebaseAuth.getInstance().signOut()
                onLogout()
            }
        ) {
            Text("Çıkış Yap")
        }
    }
}