package xyz.mackan.tradfrimusicsync

import android.content.Context
import android.util.Log
import okhttp3.*;
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException

object TradfriController {
    var gatewayIp: String? = null
    private var token: String? = null

    fun discoverGateway(onFound: (ip: String) -> Unit) {
        // Simplified placeholder for UDP discovery
        // Replace with proper CoAP if needed
        // For now, you can set gatewayIp manually
    }

    fun authenticateGateway(context: Context, securityCode: String, onTokenReceived: (String) -> Unit) {
        val ip = gatewayIp ?: return
        val url = "http://$ip:8080/15011/9063"
        val json = """{"9090":"$securityCode"}"""

        val request = Request.Builder()
            .url(url)
            .post(RequestBody.create("application/json".toMediaTypeOrNull(), json))
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("Tradfri", "Auth failed: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: return
                token = JSONObject(body).getString("9091")
                onTokenReceived(token!!)
            }
        })
    }

    fun setLightBrightness(context: Context, lightId: String, brightness: Int) {
        val ip = gatewayIp ?: return
        val tok = token ?: return
        val url = "http://$ip:8080/15001/$lightId"
        val json = """{"3311":[{"5850":$brightness}]}"""

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $tok")
            .put(RequestBody.create("application/json".toMediaTypeOrNull(), json))
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("Tradfri", "Failed to set light: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                Log.d("Tradfri", "Light set: ${response.code}")
            }
        })
    }
}
