package com.architect.pro

import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.util.UUID

private val Gold = Color(0xFFD9B77B)
private val Navy = Color(0xFF101820)
private val Panel = Color(0xFF1C2934)
private val Muted = Color(0xFF9BAEBB)

data class RoomPlan(
    val name: String,
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Gold,
                    background = Navy,
                    surface = Panel,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                ArchitectApp()
            }
        }
    }

    private fun preview(file: File): Bitmap? {
        if (!file.exists()) return null

        return runCatching {
            val header = ByteArray(4)
            file.inputStream().use { it.read(header) }

            if (String(header) == "%PDF") {
                ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                ).use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        renderer.openPage(0).use { page ->
                            val scale = 1400f /
                                maxOf(page.width, page.height)

                            val bitmap = Bitmap.createBitmap(
                                (page.width * scale).toInt()
                                    .coerceAtLeast(1),
                                (page.height * scale).toInt()
                                    .coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )

                            bitmap.eraseColor(android.graphics.Color.WHITE)

                            page.render(
                                bitmap,
                                null,
                                null,
                                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                            )

                            bitmap
                        }
                    }
                }
            } else {
                val options = BitmapFactory.Options()
                options.inJustDecodeBounds = true

                BitmapFactory.decodeFile(file.path, options)

                var sample = 1

                while (
                    maxOf(options.outWidth, options.outHeight) /
                    sample > 1600
                ) {
                    sample *= 2
                }

                options.inJustDecodeBounds = false
                options.inSampleSize = sample

                BitmapFactory.decodeFile(file.path, options)
            }
        }.getOrNull()
    }

    @Composable
    fun ArchitectApp() {

        val root = remember {
            File(filesDir, "projects").apply { mkdirs() }
        }

        var projects by remember {
            mutableStateOf(
                root.listFiles()
                    ?.filter { it.isDirectory }
                    ?: emptyList()
            )
        }

        var current by remember {
            mutableStateOf<File?>(null)
        }

        var screen by remember { mutableStateOf("Accueil") }

        var name by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Villa") }

        var length by remember { mutableStateOf("") }
        var width by remember { mutableStateOf("") }
        var height by remember { mutableStateOf("3") }
        var floors by remember { mutableStateOf("1") }
        var price by remember { mutableStateOf("") }

        var status by remember { mutableStateOf("") }

        var image by remember {
            mutableStateOf<Bitmap?>(null)
        }

        var rooms by remember {
            mutableStateOf<List<RoomPlan>>(emptyList())
        }

        var roomName by remember { mutableStateOf("") }
        var roomX by remember { mutableStateOf("0") }
        var roomY by remember { mutableStateOf("0") }
        var roomW by remember { mutableStateOf("3") }
        var roomH by remember { mutableStateOf("4") }

        var zoom by remember { mutableStateOf(1f) }

        fun number(value: String): Double? =
            value.replace(',', '.')
                .toDoubleOrNull()
                ?.takeIf { it.isFinite() }

        fun saveProject() {
            val dir = current ?: return

            val array = JSONArray()

            rooms.forEach {
                array.put(
                    JSONObject()
                        .put("name", it.name)
                        .put("x", it.x)
                        .put("y", it.y)
                        .put("w", it.w)
                        .put("h", it.h)
                )
            }

            val json = JSONObject()
                .put("name", name)
                .put("city", city)
                .put("address", address)
                .put("type", type)
                .put("length", length)
                .put("width", width)
                .put("height", height)
                .put("floors", floors)
                .put("price", price)
                .put("rooms", array)

            runCatching {
                File(dir, "project.json").writeText(json.toString())
            }.onSuccess {
                status = "Projet enregistré."
            }.onFailure {
                status = "Erreur : ${it.message}"
            }
        }

        fun openProject(dir: File) {
            current = dir

            val json = runCatching {
                JSONObject(
                    File(dir, "project.json").readText()
                )
            }.getOrDefault(JSONObject())

            name = json.optString("name")
            city = json.optString("city")
            address = json.optString("address")
            type = json.optString("type", "Villa")
            length = json.optString("length")
            width = json.optString("width")
            height = json.optString("height", "3")
            floors = json.optString("floors", "1")
            price = json.optString("price")

            val array = json.optJSONArray("rooms") ?: JSONArray()

            rooms = (0 until array.length()).mapNotNull { index ->
                val r = array.optJSONObject(index)

                if (r == null) null else RoomPlan(
                    r.optString("name"),
                    r.optDouble("x", 0.0),
                    r.optDouble("y", 0.0),
                    r.optDouble("w", 3.0),
                    r.optDouble("h", 4.0)
                )
            }

            image = preview(File(dir, "source"))
            status = ""
            screen = "Projet"
        }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    val dir = requireNotNull(current)
                    val temp = File(dir, "source.tmp")

                    try {
                        requireNotNull(
                            contentResolver.openInputStream(uri)
                        ).use { input ->
                            temp.outputStream().use { output ->
                                val buffer = ByteArray(8192)
                                var total = 0L

                                while (true) {
                                    val n = input.read(buffer)
                                    if (n < 0) break
                                    total += n

                                    require(total <= 20L * 1024 * 1024) {
                                        "Fichier limité à 20 Mo"
                                    }

                                    output.write(buffer, 0, n)
                                }
                            }
                        }

                        check(temp.renameTo(File(dir, "source")))
                    } finally {
                        if (temp.exists()) temp.delete()
                    }

                    image = preview(File(dir, "source"))
                    status = if (image != null)
                        "Plan importé avec succès."
                    else
                        "Fichier importé, aperçu indisponible."
                }.onFailure {
                    status = "Erreur : ${it.message}"
                }
            }
        }

        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf("Accueil", "Projets", "Studio", "Réglages")
                        .forEach { item ->

                            NavigationBarItem(
                                selected = screen == item,
                                onClick = { screen = item },
                                icon = {
                                    Text(
                                        when (item) {
                                            "Accueil" -> "⌂"
                                            "Projets" -> "▤"
                                            "Studio" -> "◇"
                                            else -> "⚙"
                                        },
                                        fontSize = 24.sp
                                    )
                                },
                                label = { Text(item) }
                            )
                        }
                }
            }
        ) { padding ->

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    "AI ARCHITECT",
                    color = Gold,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "PRO  •  ARCHITECTURE STUDIO",
                    color = Muted,
                    fontSize = 12.sp
                )

                HorizontalDivider(color = Gold.copy(alpha = 0.3f))

                when (screen) {

                    "Accueil" -> {

                        Text(
                            "Votre espace architectural",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Panel
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                Modifier.padding(24.dp),
                                verticalArrangement =
                                    Arrangement.spacedBy(12.dp)
                            ) {
                                Canvas(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                ) {
                                    val a = Offset(
                                        size.width * .15f,
                                        size.height * .5f
                                    )
                                    val b = Offset(
                                        size.width * .5f,
                                        size.height * .15f
                                    )
                                    val c = Offset(
                                        size.width * .85f,
                                        size.height * .5f
                                    )
                                    val d = Offset(
                                        size.width * .5f,
                                        size.height * .85f
                                    )

                                    drawLine(Gold, a, b, 3f)
                                    drawLine(Gold, b, c, 3f)
                                    drawLine(Gold, c, d, 3f)
                                    drawLine(Gold, d, a, 3f)
                                    drawLine(Gold, a, c, 2f)
                                    drawLine(Gold, b, d, 2f)
                                }

                                Text(
                                    "Créez votre prochain projet",
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Terrain, plans et conception.",
                                    color = Muted
                                )

                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        val dir = File(
                                            root,
                                            UUID.randomUUID().toString()
                                        ).apply { mkdirs() }

                                        File(dir, "project.json")
                                            .writeText(
                                                JSONObject()
                                                    .put("name", "Nouveau projet")
                                                    .toString()
                                            )

                                        projects = projects + dir
                                        openProject(dir)
                                    }
                                ) {
                                    Text("+ Nouveau projet")
                                }
                            }
                        }

                        Text(
                            "Mes projets : ${projects.size}",
                            fontSize = 20.sp
                        )

                        OutlinedButton(
                            onClick = { screen = "Projets" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ouvrir la bibliothèque")
                        }

                        FeatureCard(
                            "Studio 2D",
                            "Dessinez et organisez vos pièces."
                        ) {
                            screen = "Studio"
                        }
                    }

                    "Projets" -> {

                        Text(
                            "Bibliothèque",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        if (projects.isEmpty()) {
                            Text("Aucun projet enregistré.")
                        }

                        projects.forEach { dir ->

                            val title = runCatching {
                                JSONObject(
                                    File(dir, "project.json").readText()
                                ).optString("name")
                            }.getOrDefault("Projet")

                            FeatureCard(
                                title,
                                "Projet enregistré localement"
                            ) {
                                openProject(dir)
                            }
                        }
                    }

                    "Projet" -> {

                        Text(
                            "Configuration du terrain",
                            style = MaterialTheme.typography.headlineSmall
                        )

                        Field("Nom du projet", name) { name = it }
                        Field("Ville", city) { city = it }
                        Field("Adresse du terrain", address) {
                            address = it
                        }

                        Text("Type de construction", color = Gold)

                        listOf(
                            "Villa",
                            "Maison",
                            "Immeuble",
                            "Appartement",
                            "Jardin"
                        ).forEach { item ->
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = type == item,
                                    onClick = { type = item }
                                )
                                Text(item)
                            }
                        }

                        Field("Longueur du terrain (m)", length, true) {
                            length = it
                        }

                        Field("Largeur du terrain (m)", width, true) {
                            width = it
                        }

                        Field("Hauteur par niveau (m)", height, true) {
                            height = it
                        }

                        Field("Nombre de niveaux", floors, true) {
                            floors = it
                        }

                        Field("Prix du sol (MAD/m²)", price, true) {
                            price = it
                        }

                        val l = number(length)
                        val w = number(width)

                        if (l != null && w != null && l > 0 && w > 0) {
                            Text(
                                "Surface : %.2f m²".format(l * w),
                                color = Gold,
                                fontSize = 24.sp
                            )

                            number(price)
                                ?.takeIf { it >= 0 }
                                ?.let {
                                    Text(
                                        "Estimation du sol : %.2f MAD"
                                            .format(l * w * it)
                                    )
                                }
                        }

                        Button(
                            onClick = {
                                picker.launch(
                                    arrayOf("image/*", "application/pdf")
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Importer un plan")
                        }

                        image?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Plan original",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                            )
                        }

                        Button(
                            onClick = { saveProject() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enregistrer le projet")
                        }

                        OutlinedButton(
                            onClick = {
                                saveProject()
                                screen = "Studio"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ouvrir le studio 2D")
                        }
                    }

                    "Studio" -> {

                        Text(
                            "Studio de conception 2D",
                            style = MaterialTheme.typography.headlineSmall
                        )

                        if (current == null) {
                            Text("Sélectionnez d'abord un projet.")

                            Button(
                                onClick = { screen = "Projets" }
                            ) {
                                Text("Mes projets")
                            }
                        } else {

                            Text(name, color = Gold)

                            val l = number(length)
                            val w = number(width)

                            if (
                                l == null || w == null ||
                                l <= 0 || w <= 0 ||
                                l > 10000 || w > 10000
                            ) {
                                Text("Renseignez les dimensions du terrain.")

                                Button(
                                    onClick = { screen = "Projet" }
                                ) {
                                    Text("Modifier le terrain")
                                }
                            } else {

                                Canvas(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .background(Color(0xFF0B141C))
                                ) {
                                    val scale = minOf(
                                        size.width / l.toFloat(),
                                        size.height / w.toFloat()
                                    ) * .85f * zoom

                                    val origin = Offset(
                                        (size.width - l.toFloat() * scale) / 2,
                                        (size.height - w.toFloat() * scale) / 2
                                    )

                                    drawRect(
                                        color = Gold.copy(alpha = .12f),
                                        topLeft = origin,
                                        size = Size(
                                            l.toFloat() * scale,
                                            w.toFloat() * scale
                                        )
                                    )

                                    drawRect(
                                        color = Gold,
                                        topLeft = origin,
                                        size = Size(
                                            l.toFloat() * scale,
                                            w.toFloat() * scale
                                        ),
                                        style =
                                            androidx.compose.ui.graphics
                                                .drawscope.Stroke(3f)
                                    )

                                    rooms.forEachIndexed { index, room ->

                                        val color = listOf(
                                            Color(0xFF468A92),
                                            Color(0xFF74699A),
                                            Color(0xFF8A7956)
                                        )[index % 3]

                                        val position = Offset(
                                            origin.x + room.x.toFloat() * scale,
                                            origin.y + room.y.toFloat() * scale
                                        )

                                        val roomSize = Size(
                                            room.w.toFloat() * scale,
                                            room.h.toFloat() * scale
                                        )

                                        drawRect(color, position, roomSize)

                                        drawRect(
                                            Color.White,
                                            position,
                                            roomSize,
                                            style =
                                                androidx.compose.ui.graphics
                                                    .drawscope.Stroke(2f)
                                        )
                                    }
                                }

                                Text("Zoom")

                                Slider(
                                    value = zoom,
                                    onValueChange = { zoom = it },
                                    valueRange = .5f..2f
                                )

                                Text(
                                    "Ajouter une pièce",
                                    color = Gold,
                                    fontSize = 21.sp
                                )

                                Field("Nom de la pièce", roomName) {
                                    roomName = it
                                }

                                Field("Position X (m)", roomX, true) {
                                    roomX = it
                                }

                                Field("Position Y (m)", roomY, true) {
                                    roomY = it
                                }

                                Field("Longueur (m)", roomW, true) {
                                    roomW = it
                                }

                                Field("Largeur (m)", roomH, true) {
                                    roomH = it
                                }

                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {

                                        val x = number(roomX)
                                        val y = number(roomY)
                                        val rw = number(roomW)
                                        val rh = number(roomH)

                                        if (
                                            x != null && y != null &&
                                            rw != null && rh != null &&
                                            x >= 0 && y >= 0 &&
                                            rw > 0 && rh > 0 &&
                                            x + rw <= l &&
                                            y + rh <= w
                                        ) {
                                            val overlaps = rooms.any {
                                                x < it.x + it.w &&
                                                x + rw > it.x &&
                                                y < it.y + it.h &&
                                                y + rh > it.y
                                            }

                                            if (overlaps) {
                                                status = "Les pièces se chevauchent."
                                            } else {
                                                rooms = rooms + RoomPlan(
                                                    roomName.ifBlank { "Pièce" },
                                                    x, y, rw, rh
                                                )
                                                saveProject()
                                            }
                                        } else {
                                            status = "Dimensions invalides."
                                        }
                                    }
                                ) {
                                    Text("+ Ajouter la pièce")
                                }

                                rooms.forEachIndexed { index, room ->
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = Panel
                                        )
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(room.name)
                                                Text(
                                                    "%.2f m²"
                                                        .format(room.w * room.h),
                                                    color = Gold
                                                )
                                            }

                                            TextButton(
                                                onClick = {
                                                    rooms = rooms.filterIndexed {
                                                        i, _ -> i != index
                                                    }
                                                    saveProject()
                                                }
                                            ) {
                                                Text("Supprimer")
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { saveProject() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Enregistrer le plan")
                                }
                            }
                        }
                    }

                    "Réglages" -> {
                        Text(
                            "Paramètres",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text("Version de développement : 0.2")
                        Text("Langue : Français")
                        Text("Stockage : Local")
                        Text("Devise : MAD")

                        HorizontalDivider()

                        Text("Services à intégrer", color = Gold)

                        Text("Analyse IA : non connectée")
                        Text("Moteur 3D : non intégré")
                        Text("Rendu photoréaliste : non disponible")
                        Text("BIM : non disponible")
                        Text("Mises à jour automatiques : non configurées")
                    }
                }

                if (status.isNotBlank()) {
                    Text(status, color = Gold)
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    @Composable
    fun Field(
        label: String,
        value: String,
        numeric: Boolean = false,
        change: (String) -> Unit
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = change,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric)
                    KeyboardType.Decimal
                else
                    KeyboardType.Text
            )
        )
    }

    @Composable
    fun FeatureCard(
        title: String,
        subtitle: String,
        action: () -> Unit
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { action() },
            colors = CardDefaults.cardColors(
                containerColor = Panel
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    title,
                    color = Gold,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(subtitle, color = Muted)
                Text("Ouvrir →", color = Gold)
            }
        }
    }
}
