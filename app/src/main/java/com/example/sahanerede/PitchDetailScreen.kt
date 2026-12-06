package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun PitchDetailScreen(
    pitch: Pitch,
    onBack: () -> Unit
) {

    // Oyuncu sayısı ve ücret hesaplama
    var playerCount by remember(pitch.id) {
        mutableStateOf(pitch.capacity)
    }

    val pricePerPerson = pitch.hourlyPrice / playerCount

    // Önümüzdeki yedi günü oluştur
    val dates = remember {
        val calendar = Calendar.getInstance(
            TimeZone.getTimeZone("Europe/Istanbul")
        )

        val dateFormat = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).apply {
            timeZone = calendar.timeZone
        }

        val displayFormat = SimpleDateFormat(
            "dd MMM EEE",
            Locale("tr", "TR")
        ).apply {
            timeZone = calendar.timeZone
        }

        List(7) {
            val date = dateFormat.format(calendar.time)
            val label = displayFormat.format(calendar.time)

            calendar.add(Calendar.DAY_OF_MONTH, 1)

            date to label
        }
    }

    // Tarih ve saat değişkenleri
    var selectedDate by remember {
        mutableStateOf(dates.first().first)
    }

    var selectedTime by remember {
        mutableStateOf("")
    }

    val timeSlots = listOf(
        "16:00", "17:00", "18:00", "19:00",
        "20:00", "21:00", "22:00", "23:00"
    )

    var bookedTimes by remember {
        mutableStateOf<List<String>>(emptyList())
    }

    var isSlotsLoading by remember {
        mutableStateOf(true)
    }

    var slotMessage by remember {
        mutableStateOf("")
    }

    // Hava durumu değişkenleri
    var weather by remember(
        pitch.id, selectedDate, selectedTime
    ) {
        mutableStateOf<WeatherInfo?>(null)
    }

    var isWeatherLoading by remember {
        mutableStateOf(false)
    }

    var weatherMessage by remember {
        mutableStateOf("")
    }

    // Rezervasyon değişkenleri
    var reservationToConfirm by remember {
        mutableStateOf<Reservation?>(null)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    var reservationMessage by remember {
        mutableStateOf("")
    }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    // Rezervasyonu Firebase'e kaydet
    fun saveReservation(reservation: Reservation) {

        if (isSaving) return

        val now = SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            Locale.US
        ).apply {
            timeZone = TimeZone.getTimeZone("Europe/Istanbul")
        }.format(Calendar.getInstance().time)

        if ("${reservation.date} ${reservation.time}" <= now) {
            reservationMessage =
                "Geçmiş saatlere rezervasyon yapılamaz."

            reservationToConfirm = null
            return
        }

        isSaving = true
        reservationMessage = ""

        val reservationData = mapOf(
            "id" to reservation.id,
            "userId" to reservation.userId,
            "pitchId" to reservation.pitchId,
            "pitchName" to reservation.pitchName,
            "date" to reservation.date,
            "time" to reservation.time,
            "playerCount" to reservation.playerCount,
            "totalPrice" to reservation.totalPrice,
            "createdAt" to ServerValue.TIMESTAMP
        )

        val updates = mapOf<String, Any>(
            "reservations/${reservation.pitchId}/${reservation.date}/${reservation.time}" to true,

            "userReservations/${reservation.userId}/${reservation.id}" to reservationData
        )

        database.reference.updateChildren(updates)
            .addOnSuccessListener {
                isSaving = false
                reservationToConfirm = null
                selectedTime = ""

                reservationMessage =
                    "Rezervasyonunuz başarıyla oluşturuldu."
            }
            .addOnFailureListener {
                isSaving = false
                reservationToConfirm = null

                reservationMessage =
                    "Rezervasyon oluşturulamadı: ${it.message}"
            }
    }

    // Hava durumu API'sinden veri getir
    LaunchedEffect(pitch.id, selectedDate, selectedTime) {

        weather = null
        weatherMessage = ""
        isWeatherLoading = false

        if (selectedTime.isEmpty()) {
            return@LaunchedEffect
        }

        val coordinates = when (pitch.id) {
            "pitch001" -> 40.765 to 29.940
            "pitch002" -> 40.753 to 30.020
            else -> null
        }

        if (coordinates == null) {
            weatherMessage = "Sahanın konumu bulunamadı."
            return@LaunchedEffect
        }

        isWeatherLoading = true

        try {
            weather = WeatherApi.getWeather(
                latitude = coordinates.first,
                longitude = coordinates.second,
                date = selectedDate,
                time = selectedTime
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            weatherMessage = "Hava durumu alınamadı."
        } finally {
            isWeatherLoading = false
        }
    }

    // Dolu saatleri Firebase'den anlık olarak takip et
    DisposableEffect(pitch.id, selectedDate) {

        isSlotsLoading = true
        bookedTimes = emptyList()
        slotMessage = ""

        val reference = database
            .getReference("reservations")
            .child(pitch.id)
            .child(selectedDate)

        val listener = object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                bookedTimes = snapshot.children.mapNotNull {
                    if (it.getValue(Boolean::class.java) == true) {
                        it.key
                    } else {
                        null
                    }
                }

                if (selectedTime in bookedTimes) {
                    selectedTime = ""
                }

                isSlotsLoading = false
            }

            override fun onCancelled(error: DatabaseError) {
                slotMessage = "Rezervasyon saatleri alınamadı."
                isSlotsLoading = false
            }
        }

        reference.addValueEventListener(listener)

        onDispose {
            reference.removeEventListener(listener)
        }
    }

    // ANA ARAYÜZ
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        TextButton(
            onClick = onBack,
            enabled = !isSaving
        ) {
            Text("← Geri Dön")
        }

        // Saha fotoğrafı ve bilgileri
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            PitchPhoto(
                pitch = pitch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    pitch.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(pitch.location)

                Text(pitch.description)

                Text("Kapasite: ${pitch.capacity} kişi")

                Text(
                    "${pitch.hourlyPrice} TL / saat",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Oyuncu sayısı ve kişi başı ücret kartı
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    "Oyuncu Sayısı",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    OutlinedButton(
                        onClick = { playerCount-- },
                        enabled = playerCount > 2 && !isSaving
                    ) {
                        Text("-")
                    }

                    Text(
                        "$playerCount kişi",
                        style = MaterialTheme.typography.titleLarge
                    )

                    OutlinedButton(
                        onClick = { playerCount++ },
                        enabled = playerCount < pitch.capacity &&
                                !isSaving
                    ) {
                        Text("+")
                    }
                }

                HorizontalDivider()

                Text("Toplam saha ücreti: ${pitch.hourlyPrice} TL")

                Text("Kişi başı ücret")

                Text(
                    String.format(
                        Locale("tr", "TR"),
                        "%.2f TL",
                        pricePerPerson
                    ),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tarih seçimi
        Text(
            "Tarih Seç",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dates.forEach { (date, label) ->

                FilterChip(
                    selected = selectedDate == date,
                    enabled = !isSaving,
                    onClick = {
                        if (selectedDate != date) {
                            selectedDate = date
                            selectedTime = ""
                            bookedTimes = emptyList()
                            isSlotsLoading = true
                            slotMessage = ""
                            reservationMessage = ""
                        }
                    },
                    label = {
                        Text(label)
                    }
                )
            }
        }

        // Saat seçimi
        Text(
            "Saat Seç",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        val currentDateTime = SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            Locale.US
        ).apply {
            timeZone = TimeZone.getTimeZone("Europe/Istanbul")
        }.format(Calendar.getInstance().time)

        if (isSlotsLoading) {

            CircularProgressIndicator()

        } else if (slotMessage.isNotEmpty()) {

            Text(
                slotMessage,
                color = MaterialTheme.colorScheme.error
            )

        } else {

            timeSlots.chunked(2).forEach { times ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    times.forEach { time ->

                        val isBooked = time in bookedTimes

                        val isPast =
                            "$selectedDate $time" <= currentDateTime

                        FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = selectedTime == time,
                            enabled = !isBooked &&
                                    !isPast &&
                                    !isSaving,

                            onClick = {
                                selectedTime = time
                                reservationMessage = ""
                            },

                            label = {
                                Text(
                                    when {
                                        isBooked -> "$time - Dolu"
                                        isPast -> "$time - Geçmiş"
                                        else -> time
                                    }
                                )
                            }
                        )
                    }
                }
            }

            Text(
                if (selectedTime.isEmpty()) {
                    "Lütfen bir saat seçin."
                } else {
                    "Seçilen saat: $selectedTime"
                },
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Maç havası değerlendirmesi
        if (selectedTime.isNotEmpty()) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Text(
                        "Maç Havası",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (isWeatherLoading) {

                        CircularProgressIndicator()

                    } else if (weatherMessage.isNotEmpty()) {

                        Text(weatherMessage)
                    }

                    weather?.let { info ->

                        val evaluation = when {
                            info.weatherCode >= 95 ->
                                "Gök gürültülü fırtına riski"

                            info.rainProbability >= 60 ||
                                    info.windSpeed >= 30 ->
                                "Olumsuz hava koşulları"

                            info.temperature < 5 ||
                                    info.temperature > 30 ||
                                    info.rainProbability >= 30 ||
                                    info.windSpeed >= 20 ->
                                "Dikkat gerektiren hava"

                            else ->
                                "Maç için elverişli görünüyor"
                        }

                        Text(
                            "${info.temperature} °C",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            "Yağış ihtimali: %${info.rainProbability}"
                        )

                        Text(
                            "Rüzgâr: ${info.windSpeed} km/sa"
                        )

                        HorizontalDivider()

                        Text(
                            evaluation,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Kaynak: Open-Meteo",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            "Tahmini değerlendirmedir.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Rezervasyon butonu
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),

            enabled = selectedTime.isNotEmpty() &&
                    selectedTime !in bookedTimes &&
                    "$selectedDate $selectedTime" > currentDateTime &&
                    !isSlotsLoading &&
                    slotMessage.isEmpty() &&
                    !isSaving,

            onClick = {
                val uid = FirebaseAuth.getInstance()
                    .currentUser?.uid

                if (uid == null) {

                    reservationMessage = "Oturum bulunamadı."

                } else {

                    reservationMessage = ""

                    val reservationId =
                        "${pitch.id}_${selectedDate}_${selectedTime}"

                    reservationToConfirm = Reservation(
                        id = reservationId,
                        userId = uid,
                        pitchId = pitch.id,
                        pitchName = pitch.name,
                        date = selectedDate,
                        time = selectedTime,
                        playerCount = playerCount,
                        totalPrice = pitch.hourlyPrice
                    )
                }
            }
        ) {
            Text("Rezervasyon Yap")
        }

        // Rezervasyon onay penceresi
        reservationToConfirm?.let { reservation ->

            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) {
                        reservationToConfirm = null
                    }
                },

                title = {
                    Text("Rezervasyonu Onayla")
                },

                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Saha: ${reservation.pitchName}")

                        Text("Tarih: ${reservation.date}")

                        Text("Saat: ${reservation.time}")

                        Text("Oyuncu sayısı: ${reservation.playerCount}")

                        Text("Toplam ücret: ${reservation.totalPrice} TL")

                        Text(
                            String.format(
                                Locale("tr", "TR"),
                                "Kişi başı: %.2f TL",
                                reservation.totalPrice /
                                        reservation.playerCount
                            )
                        )
                    }
                },

                confirmButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            saveReservation(reservation)
                        }
                    ) {
                        Text(
                            if (isSaving)
                                "Kaydediliyor..."
                            else
                                "Onayla"
                        )
                    }
                },

                dismissButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            reservationToConfirm = null
                        }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }

        Text(reservationMessage)

        Spacer(modifier = Modifier.height(12.dp))
    }
}