package com.unsa.busunsa.data.repo

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Lee `/buses` de Firebase Realtime Database según docs/CONTRATO_JSON.md. */
class FirebaseBusRepository(
    private val db: FirebaseDatabase =
        FirebaseDatabase.getInstance("https://busunsa-default-rtdb.firebaseio.com/")
) : BusRepository {

    override fun observarBuses(): Flow<List<BusPosicion>> = callbackFlow {
        val ref = db.getReference("buses")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val buses = snapshot.children.mapNotNull { it.aBusPosicion() }
                    .filter { it.enServicio }
                trySend(buses)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** Convierte un nodo de Firebase. Si falta un campo obligatorio, se ignora el bus. */
    private fun DataSnapshot.aBusPosicion(): BusPosicion? {
        fun num(campo: String) = (child(campo).value as? Number)
        return BusPosicion(
            busId = key ?: return null,
            rutaId = num("rutaId")?.toInt() ?: return null,
            lat = num("lat")?.toDouble() ?: return null,
            lng = num("lng")?.toDouble() ?: return null,
            accuracy = num("accuracy")?.toDouble() ?: return null,
            velocidad = num("velocidad")?.toDouble() ?: 0.0,
            sentido = Sentido.desde(child("sentido").value as? String),
            ingresos = num("ingresos")?.toInt() ?: 0,
            capacidad = num("capacidad")?.toInt()?.takeIf { it > 0 } ?: return null,
            enServicio = child("enServicio").value as? Boolean ?: true,
            timestamp = num("timestamp")?.toLong() ?: return null
        )
    }
}
