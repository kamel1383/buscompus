package com.example.buscampus

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "buscampus")
private val cleFavoris = stringSetPreferencesKey("lignes_favorites")

class FavorisStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val favoris = store.data.map { preferences ->
        preferences[cleFavoris].orEmpty()
    }

    suspend fun basculerFavori(ligneId: Int) {
        val id = ligneId.toString()
        store.edit { preferences ->
            val actuels = preferences[cleFavoris].orEmpty()
            preferences[cleFavoris] =
                if (id in actuels) actuels - id else actuels + id
        }
    }
}