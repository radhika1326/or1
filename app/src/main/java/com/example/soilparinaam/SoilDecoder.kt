package com.example.soilparinaam
data class SoilData(
    val moisture: Float,
    val temperature: Float,
    val conductivity: Float,
    val ph: Float,
    val nitrogen: Int,
    val phosphorus: Int,
    val potassium: Int,
    val salinity: Float
)

object SoilDecoder {

    fun decode(hexResponse: ByteArray): SoilData? {
        return try {
            if (hexResponse.size < 19) return null
            val moisture     = getRegister(hexResponse, 3)  / 10f
            val temperature  = getRegister(hexResponse, 5)  / 10f
            val conductivity = getRegister(hexResponse, 7)  / 10f
            val ph           = getRegister(hexResponse, 9)  / 10f
            val nitrogen     = getRegister(hexResponse, 11)
            val phosphorus   = getRegister(hexResponse, 13)
            val potassium    = getRegister(hexResponse, 15)
            val salinity     = getRegister(hexResponse, 17) / 10f
            SoilData(moisture, temperature, conductivity, ph, nitrogen, phosphorus, potassium, salinity)
        } catch (e: Exception) { null }
    }

    private fun getRegister(data: ByteArray, index: Int): Int {
        val high = data[index].toInt() and 0xFF
        val low  = data[index + 1].toInt() and 0xFF
        return (high shl 8) or low
    }
}