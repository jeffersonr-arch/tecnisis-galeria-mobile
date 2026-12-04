package com.tecnisis.galeria.data.repository

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * HU13: escucha en tiempo real común a los repositorios (antes repetida en cada uno).
 * Emite los documentos en cada cambio; si Firestore falla, cierra el Flow con el error
 * propio que devuelve [mapearError]; al dejar de observar, quita el listener.
 */
internal fun Query.escuchar(
    mapearError: (FirebaseFirestoreException) -> Throwable
): Flow<List<DocumentSnapshot>> = callbackFlow {
    val registro = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(mapearError(error))
            return@addSnapshotListener
        }
        trySend(snapshot?.documents.orEmpty())
    }
    awaitClose { registro.remove() }
}

/** HU13: lo mismo para un solo documento; emite null si no existe. */
internal fun DocumentReference.escuchar(
    mapearError: (FirebaseFirestoreException) -> Throwable
): Flow<DocumentSnapshot?> = callbackFlow {
    val registro = addSnapshotListener { doc, error ->
        if (error != null) {
            close(mapearError(error))
            return@addSnapshotListener
        }
        trySend(if (doc != null && doc.exists()) doc else null)
    }
    awaitClose { registro.remove() }
}