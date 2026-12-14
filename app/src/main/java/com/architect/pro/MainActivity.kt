package com.architect.pro
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.io.File
import java.util.UUID

class MainActivity: ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFF70D9C6))) { Studio() } } }
 @Composable fun Studio() {
 val root = File(filesDir,"projects").apply { mkdirs() }
 var projects by remember { mutableStateOf(root.listFiles()?.filter { it.isDirectory }?.toList() ?: emptyList()) }
 var current by remember { mutableStateOf<File?>(null) }
 var name by remember { mutableStateOf("") }; var length by remember { mutableStateOf("") }; var width by remember { mutableStateOf("") }; var height by remember { mutableStateOf("") }; var price by remember { mutableStateOf("") }
 var status by remember { mutableStateOf("") }; var view3d by remember { mutableStateOf(false) }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
  if(uri!=null) { try { val dir=requireNotNull(current); val tmp=File(dir,"source.tmp"); contentResolver.openInputStream(uri)!!.use { input -> tmp.outputStream().use { out -> val b=ByteArray(8192); var total=0L; while(true){ val n=input.read(b); if(n<0)break; total+=n; require(total<=20L*1024*1024){"File exceeds 20 MB"}; out.write(b,0,n) } } }; check(tmp.renameTo(File(dir,"source"))); status="Original imported. No dimensions inferred." } catch(e:Exception){ status=e.message ?: "Import failed" } }
 }
 fun open(dir:File){ current=dir; val j=runCatching { JSONObject(File(dir,"project.json").readText()) }.getOrDefault(JSONObject()); name=j.optString("name"); length=j.optString("length"); width=j.optString("width"); height=j.optString("height"); price=j.optString("price"); status="" }
 Surface(Modifier.fillMaxSize()) { Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
 Text("AI ARCHITECT PRO",style=MaterialTheme.typography.headlineMedium); Text("Architecture workspace • Phase 1")
 if(current==null){ Button(onClick={ val d=File(root,UUID.randomUUID().toString()).apply{mkdirs()}; File(d,"project.json").writeText(JSONObject().put("name","New project").toString()); projects=projects+d; open(d) }){Text("New project")}; projects.forEach { d -> OutlinedButton(onClick={open(d)}){Text(runCatching{JSONObject(File(d,"project.json").readText()).optString("name")}.getOrDefault(d.name))} } }
 else { OutlinedButton(onClick={current=null}){Text("Project library")}; OutlinedTextField(name,{name=it},label={Text("Project name")}); Button(onClick={picker.launch(arrayOf("image/*","application/pdf"))}){Text("Import original plan")}; Text("Manual rectangular concept — not AI extraction")
 OutlinedTextField(length,{length=it},label={Text("Known length (m)")}); OutlinedTextField(width,{width=it},label={Text("Known width (m)")}); OutlinedTextField(height,{height=it},label={Text("Known height (m)")}); OutlinedTextField(price,{price=it},label={Text("Floor unit price (MAD/m²), optional")})
 val l=length.toDoubleOrNull(); val w=width.toDoubleOrNull(); val h=height.toDoubleOrNull(); val valid=listOf(l,w,h).all{it!=null && it.isFinite() && it>0 && it<=10000}
 Button(onClick={ val j=JSONObject().put("name",name).put("length",length).put("width",width).put("height",height).put("price",price); File(current!!,"project.json").writeText(j.toString()); status="Saved locally" }){Text("Save project")}
 if (valid) {
    val l = l!!
    val w = w!!
    val h = h!!
    val area = l * w

    Text("Floor area: %.2f m²".format(area))

    price.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it >= 0 }
        ?.let {
            Text("Floor estimate: %.2f MAD".format(area * it))
        }

    Row {
        TextButton(onClick = { view3d = false }) {
            Text("2D")
        }
        TextButton(onClick = { view3d = true }) {
            Text("Axonometric")
        }
    }

    Canvas(
        Modifier.fillMaxWidth()
            .height(260.dp)
            .background(Color(0xFF18282D))
    ) {
        val s = minOf(
            size.width / (l + w + 1).toFloat(),
            size.height / (l + w + h + 1).toFloat()
        ) * 0.8f

        fun p(x: Double, y: Double, z: Double): Offset {
            return if (view3d) {
                Offset(
                    size.width / 2 + ((x - y) * s).toFloat(),
                    size.height * 0.55f +
                        ((x + y) * s * 0.4 - z * s).toFloat()
                )
            } else {
                Offset(
                    size.width * 0.1f + (x * s).toFloat(),
                    size.height * 0.1f + (y * s).toFloat()
                )
            }
        }

        val pts = listOf(
            p(0.0, 0.0, 0.0),
            p(l, 0.0, 0.0),
            p(l, w, 0.0),
            p(0.0, w, 0.0)
        )

        for (i in 0..3) {
            drawLine(
                Color.Cyan,
                pts[i],
                pts[(i + 1) % 4],
                3f
            )
        }

        if (view3d) {
            val top = listOf(
                p(0.0, 0.0, h),
                p(l, 0.0, h),
                p(l, w, h),
                p(0.0, w, h)
            )

            for (i in 0..3) {
                drawLine(
                    Color.LightGray,
                    top[i],
                    top[(i + 1) % 4],
                    3f
                )
                drawLine(
                    Color.LightGray,
                    pts[i],
                    top[i],
                    3f
                )
            }
        }
    }
}
 Text(status); Text("AI analysis, BIM, photorealism and engineering validation are not available in this build.") }
 } }
 }
}
