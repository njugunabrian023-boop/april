package com.example.carparkingsystem.data

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.example.carparkingsystem.models.CarModel
import com.example.carparkingsystem.navigation.ROUTE_DASHBOARD
import com.example.carparkingsystem.navigation.ROUTE_VIEW_CAR
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttp
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.io.InputStream

class CarViewModel:ViewModel() {
    val cloudinaryUrl = "https://api.cloudinary.com/dkcu3l6aa/dj3uizrt3/image/upload"
    val uploadPreset = "photos_folder"

    fun uploadCar(imageUri: Uri?,plateNumber:String,vehicleType:String,driverName:String,phoneNumber:String,
                  color:String,entryDateTime:String,
                      context: Context,navController: NavController){

        viewModelScope.launch (Dispatchers.IO){
            try {
                val imageUrl = imageUri?.let { uploadToCloudinary(context,it) }
                val ref = FirebaseDatabase.getInstance().getReference("Cars").push()
                val carData = mapOf(
                    "id" to ref.key,
                    "plateNumber" to plateNumber,
                    "vehicleType" to vehicleType,
                    "driverName" to driverName,
                    "phoneNumber" to phoneNumber,
                    "color" to color,
                    "entryDateTime" to System.currentTimeMillis(),

                    "imageUrl" to imageUrl
                )
                ref.setValue(carData).await()
                withContext(Dispatchers.Main){
                    Toast.makeText(context,"Car saved Successfully",Toast.LENGTH_LONG).show()
                    navController.navigate(ROUTE_DASHBOARD)
                }

            }catch (e: Exception){
                withContext(Dispatchers.Main){
                    Toast.makeText(context,"Car not saved",Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun uploadToCloudinary(context:Context,uri: Uri):String{
        val contentResolver = context.contentResolver
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        val fileBytes = inputStream?.readBytes() ?: throw  Exception("Image read failed")
        val requestBody = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file","image.jpg",
                RequestBody.create("image/*".toMediaTypeOrNull(),fileBytes))
            .addFormDataPart("upload_preset",uploadPreset).build()
        val request = Request.Builder().url(cloudinaryUrl).post(requestBody).build()
        val response = OkHttpClient().newCall(request).execute()
        if(!response.isSuccessful) throw Exception("Upload failed")
        val responseBody = response.body?.string()
        val secureUrl = Regex("\"secure_url\":\"(.*?)\"")
            .find(responseBody ?: "")?.groupValues?.get(1)
        return secureUrl ?: throw Exception("Failed to get image URL")
    }
    private val _cars = mutableStateListOf<CarModel>()
    val cars: List<CarModel> get() = _cars
    fun fetchCar(context: Context){
        val ref = FirebaseDatabase.getInstance().getReference("Cars")
        ref.get().addOnSuccessListener {
            snapshot ->
            _cars.clear()
            for (child in snapshot.children){
                val car = child.getValue(CarModel::class.java)
                car?.let {
                    it.id = child.key
                    _cars.add(it) }
            }
        }.addOnFailureListener {
            Toast.makeText(context,"Failed to fetch cars",Toast.LENGTH_LONG).show()

    }

    }





    fun updateCar(
        carId : String,
        plateNumber: String,
        vehicleType: String,
        driverName: String,
        phoneNumber: String,
        color: String,
        entryDateTime: String,
        imageUri: Uri?,
        context: Context,
        navController: NavController
    ){
        viewModelScope.launch (Dispatchers.IO){
            try {
                val imageUrl = imageUri?.let { uploadToCloudinary(context,it) }
                val updateCar = mapOf(
                    "id" to carId,
                    "plateNumber" to plateNumber,
                    "vehicleType" to vehicleType,
                    "color" to color,
                    "entryDateTime" to entryDateTime,
                    "user_selected_time" to entryDateTime,
                    "driverName" to driverName,
                    "phoneNumber" to phoneNumber,
                    "imageUrl" to imageUrl
                )
                val ref = FirebaseDatabase.getInstance()
                    .getReference("Cars")
                    .child(carId)
                ref.setValue(updateCar).await()
                fetchCar(context)
                withContext(Dispatchers.Main){
                    Toast.makeText(context,"Car Updated Successfully!!", Toast.LENGTH_LONG).show()
                    navController.navigate(ROUTE_VIEW_CAR)
                }
            } catch (e: Exception){
                withContext(Dispatchers.Main){
                    Toast.makeText(context, "Car Update Failed!!", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun deleteCar(carId: String, context: Context){
        val ref = FirebaseDatabase.getInstance().getReference("Cars").child(carId)
        ref.removeValue().addOnSuccessListener {
            _cars.removeAll { it.id == carId }
        }.addOnFailureListener {
            Toast.makeText(context,"Car not deleted",Toast.LENGTH_LONG).show()}
    }


}


