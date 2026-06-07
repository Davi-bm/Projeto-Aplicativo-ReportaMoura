package com.example.projetofinal

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream

class RegistroOcorrenciaActivity : AppCompatActivity() {

    private lateinit var edtTitulo: EditText
    private lateinit var edtDescricao: EditText
    private lateinit var imgPreview: ImageView
    private lateinit var btnSelecionar: Button
    private lateinit var btnEnviar: Button

    private var base64Image: String? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageUri = result.data?.data
            val bitmap = if (imageUri != null) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    val source = android.graphics.ImageDecoder.createSource(this.contentResolver, imageUri)
                    android.graphics.ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(this.contentResolver, imageUri)
                }
            } else {
                result.data?.extras?.get("data") as? Bitmap
            }
            
            bitmap?.let {
                processAndShowImage(it)
            }
        }
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            abrirCamera()
        } else {
            Toast.makeText(this, "Permissão da câmera é necessária para tirar fotos", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registro_ocorrencia)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        edtTitulo = findViewById(R.id.edtTitulo)
        edtDescricao = findViewById(R.id.edtDescricao)
        imgPreview = findViewById(R.id.imgPreview)
        btnSelecionar = findViewById(R.id.btnSelecionarFoto)
        btnEnviar = findViewById(R.id.btnEnviarOcorrencia)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        btnSelecionar.setOnClickListener {
            showImageOptions()
        }

        btnEnviar.setOnClickListener {
            enviarOcorrencia()
        }
    }

    private fun showImageOptions() {
        val options = arrayOf("Tirar Foto", "Escolher da Galeria")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Selecione uma opção")
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> checarPermissaoECamera()
                1 -> abrirGaleria()
            }
        }
        builder.show()
    }

    private fun checarPermissaoECamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            abrirCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun abrirCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        pickImageLauncher.launch(intent)
    }

    private fun abrirGaleria() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImageLauncher.launch(intent)
    }

    private fun processAndShowImage(bitmap: Bitmap) {
        val width = (bitmap.width * 0.6).toInt()
        val height = (bitmap.height * 0.6).toInt()
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, width, height, true)
        
        imgPreview.setImageBitmap(scaledBitmap)
        imgPreview.visibility = View.VISIBLE

        val outputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        val byteArray = outputStream.toByteArray()
        base64Image = Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    private fun enviarOcorrencia() {
        val titulo = edtTitulo.text.toString()
        val descricao = edtDescricao.text.toString()

        if (titulo.isEmpty() || descricao.isEmpty() || base64Image == null) {
            Toast.makeText(this, "Preencha todos os campos e adicione uma foto", Toast.LENGTH_SHORT).show()
            return
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && 
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 100)
            return
        }

        obterLocalizacaoESalvar(titulo, descricao)
    }

    @SuppressLint("MissingPermission")
    private fun obterLocalizacaoESalvar(titulo: String, descricao: String) {
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            val lat = location?.latitude ?: 0.0
            val lng = location?.longitude ?: 0.0
            
            salvarNoFirestore(titulo, descricao, lat, lng)
        }
    }

    private fun salvarNoFirestore(titulo: String, descricao: String, lat: Double, lng: Double) {
        val db = FirebaseFirestore.getInstance()
        
        val ocorrencia = hashMapOf(
            "titulo" to titulo,
            "descricao" to descricao,
            "imagemBase64" to base64Image,
            "latitude" to lat,
            "longitude" to lng,
            "status" to "pendente",
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("ocorrencias")
            .add(ocorrencia)
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.msg_sucesso), Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                Log.e("FIRESTORE", "Erro ao salvar ocorrencia", e)
                Toast.makeText(this, "Erro ao salvar no Firestore: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}